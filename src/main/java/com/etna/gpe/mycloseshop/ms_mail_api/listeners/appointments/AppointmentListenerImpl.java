package com.etna.gpe.mycloseshop.ms_mail_api.listeners.appointments;

import com.etna.gpe.mycloseshop.ms_mail_api.events.AppointmentCreatedEvent;
import com.etna.gpe.mycloseshop.ms_mail_api.mappers.appointment.IAppointmentMapper;
import com.etna.gpe.mycloseshop.ms_mail_api.services.mail.IMailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class AppointmentListenerImpl implements IAppointmentListener {

    private final IMailService mailService;
    private final RabbitTemplate rabbitTemplate;
    private final IAppointmentMapper appointmentMapper;

    private final Logger logger = LoggerFactory.getLogger(AppointmentListenerImpl.class);
    private final TopicExchange appointmentExchange;

    @Value("${rabbitmq.routing-keys.mailSent}")
    String mailSentRoutingKey;

    public AppointmentListenerImpl(
            IMailService mailService,
            RabbitTemplate rabbitTemplate,
            IAppointmentMapper appointmentMapper,
            TopicExchange appointmentExchange
    ) {
        this.mailService = mailService;
        this.rabbitTemplate = rabbitTemplate;
        this.appointmentMapper = appointmentMapper;
        this.appointmentExchange = appointmentExchange;
    }

    @Override
    @RabbitListener(queues = "appointments-created-queue")
    public void onAppointmentCreated(AppointmentCreatedEvent event) {
        try {
            logger.info("Message received: {}", event);
            // Convertir et envoyer l'email
            mailService.sendAppointmentConfirmation(appointmentMapper.toDto(event));

            // Envoyer un message de confirmation sur la queue `mail.sent`
            rabbitTemplate.convertAndSend(appointmentExchange.getName(), mailSentRoutingKey, event);
        } catch (Exception e) {
            logger.error("Failed to process appointment created event", e);
        }
    }
}
