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
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

@Component
public class AppointmentListenerImpl implements IAppointmentListener {

    private final IMailService mailService;
    private final RabbitTemplate rabbitTemplate;
    private final IAppointmentMapper appointmentMapper;
    private final IUserService userService;

    private final Logger logger = LoggerFactory.getLogger(AppointmentListenerImpl.class);
    private final TopicExchange appointmentExchange;

    @Value("${rabbitmq.routing-keys.mailSent}")
    String mailSentRoutingKey;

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
            String userId = event.getClientId(); // Assurez-vous que votre event contient bien l'ID du client

            if (userId == null || userId.isEmpty()) {
                logger.error("Client ID is missing in the appointment event");
                return;
            }

            // Récupérer les informations utilisateur de manière asynchrone
            CompletableFuture<UserInfoDto> userInfoFuture = userService.getUserInfo(userId);

            userInfoFuture.thenAccept(userInfo -> {
                try {
                    logger.info("User information received: {}", userInfo);

                    // Mettre à jour le DTO avec les informations utilisateur
                    // IMPORTANT: stocker le résultat car AppointmentDto est immuable
                    AppointmentDto updatedAppointmentDto = appointmentDto.updateWithUserInfo(userInfo);

                    // Vérifier si l'email est bien défini
                    if (updatedAppointmentDto.client() == null || updatedAppointmentDto.client().email() == null) {
                        logger.error("Client email is null after updating with user info. User info: {}, Updated appointment: {}",
                                userInfo, updatedAppointmentDto);
                        return;
                    }

                    // Envoyer l'email avec les informations complètes
                    mailService.sendAppointmentConfirmation(updatedAppointmentDto);

                    // Envoyer un message de confirmation sur la queue `mail.sent`
                    rabbitTemplate.convertAndSend(appointmentExchange.getName(), mailSentRoutingKey, event);

                    logger.info("Email sent successfully for appointment: {}", updatedAppointmentDto.id());
                } catch (Exception e) {
                    logger.error("Error while sending email with user info", e);
                }
            }).exceptionally(ex -> {
                logger.error("Failed to get user information: {}", ex.getMessage());
                return null;
            });
        } catch (Exception e) {
            logger.error("Failed to process appointment created event", e);
        }
    }
}
