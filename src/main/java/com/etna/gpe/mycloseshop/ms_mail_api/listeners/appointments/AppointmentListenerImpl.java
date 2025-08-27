package com.etna.gpe.mycloseshop.ms_mail_api.listeners.appointments;

import com.etna.gpe.mycloseshop.ms_mail_api.dto.appointment.AppointmentDto;
import com.etna.gpe.mycloseshop.ms_mail_api.dto.user.UserInfoDto;
import com.etna.gpe.mycloseshop.ms_mail_api.events.AppointmentCreatedEvent;
import com.etna.gpe.mycloseshop.ms_mail_api.mappers.appointment.IAppointmentMapper;
import com.etna.gpe.mycloseshop.ms_mail_api.services.mail.IMailService;
import com.etna.gpe.mycloseshop.ms_mail_api.services.user.IUserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Component
public class AppointmentListenerImpl implements IAppointmentListener {

    private final IMailService mailService;
    private final RabbitTemplate rabbitTemplate;
    private final IAppointmentMapper appointmentMapper;
    private final IUserService userService;

    private final Logger logger = LoggerFactory.getLogger(AppointmentListenerImpl.class);
    private final TopicExchange appointmentExchange;

    // File d'attente pour stocker les rendez-vous en attente d'informations utilisateur
    private final Map<String, PendingAppointment> pendingAppointments = new ConcurrentHashMap<>();

    @Value("${rabbitmq.routing-keys.mailSent}")
    String mailSentRoutingKey;

    @Value("${rabbitmq.retry.max-attempts:5}")
    private int maxRetryAttempts;

    @Value("${rabbitmq.retry.delay-seconds:60}")
    private int retryDelaySeconds;

    public AppointmentListenerImpl(
            IMailService mailService,
            RabbitTemplate rabbitTemplate,
            IAppointmentMapper appointmentMapper,
            TopicExchange appointmentExchange,
            IUserService userService
    ) {
        this.mailService = mailService;
        this.rabbitTemplate = rabbitTemplate;
        this.appointmentMapper = appointmentMapper;
        this.appointmentExchange = appointmentExchange;
        this.userService = userService;
    }

    @Override
    @RabbitListener(queues = "appointments-created-queue")
    public void onAppointmentCreated(AppointmentCreatedEvent event) {
        try {
            logger.info("Message received: {}", event);

            // Convertir en DTO et récupérer l'ID utilisateur
            var appointmentDto = appointmentMapper.toDto(event);
            String userId = event.getClientId();

            if (userId == null || userId.isEmpty()) {
                logger.error("Client ID is missing in the appointment event");
                return;
            }

            // Créer un PendingAppointment pour suivre les tentatives
            PendingAppointment pending = new PendingAppointment(
                    appointmentDto,
                    event,
                    userId,
                    0,
                    System.currentTimeMillis()
            );

            // Stocker dans la file d'attente
            pendingAppointments.put(appointmentDto.id(), pending);

            // Première tentative de récupération des informations utilisateur
            processUserInfoRequest(pending);

        } catch (Exception e) {
            logger.error("Failed to process appointment created event", e);
        }
    }

    @Override
    @RabbitListener(queues = "appointments-paid-queue")
    public void onAppointmentPaid(AppointmentCreatedEvent event) {
        // Cette méthode peut être implémentée si nécessaire pour gérer les paiements
        logger.info("Received appointment paid event: {}", event);

        var appointmentDto = appointmentMapper.toDto(event);
        String userId = event.getClientId();

        if (userId == null || userId.isEmpty()) {
            logger.error("Client ID is missing in the appointment event");
            return;
        }

        // Créer un PendingAppointment pour suivre les tentatives
        PendingAppointment pending = new PendingAppointment(
                appointmentDto,
                event,
                userId,
                0,
                System.currentTimeMillis()
        );

        // Stocker dans la file d'attente
        pendingAppointments.put(appointmentDto.id(), pending);

        // Première tentative de récupération des informations utilisateur
        processUserInfoRequest(pending);

    }

    private void processUserInfoRequest(PendingAppointment pending) {
        // Incrémenter le compteur de tentatives
        pending.incrementAttempts();

        logger.info("Tentative #{} de récupération des informations utilisateur pour le rendez-vous {}",
                pending.getAttempts(), pending.getAppointmentDto().id());

        // Récupérer les informations utilisateur de manière asynchrone
        CompletableFuture<UserInfoDto> userInfoFuture = userService.getUserInfo(pending.getUserId());

        userInfoFuture.thenAccept(userInfo -> {
            try {
                logger.info("User information received: {}", userInfo);

                // Supprimer de la liste des rendez-vous en attente
                pendingAppointments.remove(pending.getAppointmentDto().id());

                // Mettre à jour le DTO avec les informations utilisateur
                AppointmentDto updatedAppointmentDto = pending.getAppointmentDto().updateWithUserInfo(userInfo);

                // Vérifier si l'email est bien défini
                if (updatedAppointmentDto.client() == null || updatedAppointmentDto.client().email() == null) {
                    logger.error("Client email is null after updating with user info. User info: {}, Updated appointment: {}",
                            userInfo, updatedAppointmentDto);
                    return;
                }

                // Envoyer l'email avec les informations complètes
                mailService.sendAppointmentConfirmation(updatedAppointmentDto);

                // Envoyer un message de confirmation sur la queue `mail.sent`
                rabbitTemplate.convertAndSend(appointmentExchange.getName(), mailSentRoutingKey, pending.getEvent());

                logger.info("Email sent successfully for appointment: {}", updatedAppointmentDto.id());
            } catch (Exception e) {
                logger.error("Error while sending email with user info", e);
            }
        }).exceptionally(ex -> {
            logger.error("Failed to get user information (attempt #{}): {}", pending.getAttempts(), ex.getMessage());

            // Vérifier si le nombre maximum de tentatives est atteint
            if (pending.getAttempts() < maxRetryAttempts) {
                // Programmer une nouvelle tentative après un délai
                long delayMillis = calculateBackoffDelay(pending.getAttempts(), retryDelaySeconds);
                pending.setNextRetryTime(System.currentTimeMillis() + delayMillis);

                logger.info("Programmation d'une nouvelle tentative dans {} secondes pour le rendez-vous {}",
                        delayMillis / 1000, pending.getAppointmentDto().id());
            } else {
                logger.error("Nombre maximum de tentatives atteint pour le rendez-vous {}. Abandon.",
                        pending.getAppointmentDto().id());

                // On peut éventuellement implémenter une file d'attente "dead letter" ici
                pendingAppointments.remove(pending.getAppointmentDto().id());
            }
            return null;
        });
    }

    /**
     * Calcul du délai avec backoff exponentiel
     */
    private long calculateBackoffDelay(int attempt, int baseDelaySeconds) {
        // Formule: min(baseDelay * 2^attempt, maxDelay)
        // Avec un jitter aléatoire entre 0.5 et 1.5
        double jitter = 0.5 + Math.random();
        long delay = (long) (baseDelaySeconds * Math.pow(2, attempt - 1) * jitter * 1000);
        return Math.min(delay, TimeUnit.MINUTES.toMillis(30)); // Max 30 minutes
    }

    /**
     * Tâche planifiée qui vérifie les rendez-vous en attente toutes les minutes
     */
    @Scheduled(fixedRate = 60000)
    @Async
    public void processRetries() {
        if (pendingAppointments.isEmpty()) {
            return;
        }

        logger.debug("Vérification des rendez-vous en attente de retry... ({} en attente)", pendingAppointments.size());
        long currentTime = System.currentTimeMillis();

        // Parcourir les rendez-vous en attente et vérifier si une nouvelle tentative est due
        pendingAppointments.values().stream()
                .filter(pending -> pending.getNextRetryTime() <= currentTime)
                .forEach(this::processUserInfoRequest);
    }

    /**
     * Classe interne pour stocker les rendez-vous en attente de traitement
     */
    private static class PendingAppointment {
        private final AppointmentDto appointmentDto;
        private final AppointmentCreatedEvent event;
        private final String userId;
        private int attempts;
        private long nextRetryTime;

        public PendingAppointment(AppointmentDto appointmentDto, AppointmentCreatedEvent event,
                                  String userId, int attempts, long nextRetryTime) {
            this.appointmentDto = appointmentDto;
            this.event = event;
            this.userId = userId;
            this.attempts = attempts;
            this.nextRetryTime = nextRetryTime;
        }

        public AppointmentDto getAppointmentDto() {
            return appointmentDto;
        }

        public AppointmentCreatedEvent getEvent() {
            return event;
        }

        public String getUserId() {
            return userId;
        }

        public int getAttempts() {
            return attempts;
        }

        public void incrementAttempts() {
            this.attempts++;
        }

        public long getNextRetryTime() {
            return nextRetryTime;
        }

        public void setNextRetryTime(long nextRetryTime) {
            this.nextRetryTime = nextRetryTime;
        }
    }
}
