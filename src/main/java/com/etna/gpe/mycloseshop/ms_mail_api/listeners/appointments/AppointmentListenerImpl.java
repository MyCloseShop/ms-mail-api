package com.etna.gpe.mycloseshop.ms_mail_api.listeners.appointments;

import com.etna.gpe.mycloseshop.ms_mail_api.events.AppointmentCreatedEvent;
import com.etna.gpe.mycloseshop.ms_mail_api.mappers.appointment.IAppointmentMapper;
import com.etna.gpe.mycloseshop.ms_mail_api.services.mail.IMailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class AppointmentListenerImpl implements IAppointmentListener {

    private final IMailService mailService;
    private final RabbitTemplate rabbitTemplate;
    private final IAppointmentMapper appointmentMapper;

    private final Logger logger = LoggerFactory.getLogger(AppointmentListenerImpl.class);

    public AppointmentListenerImpl(
            IMailService mailService, RabbitTemplate rabbitTemplate, IAppointmentMapper appointmentMapper
    ) {
        this.mailService = mailService;
        this.rabbitTemplate = rabbitTemplate;
        this.appointmentMapper = appointmentMapper;
    }

    @Override
    @RabbitListener(queues = "appointment-created-queue")
    public void onAppointmentCreated(AppointmentCreatedEvent event) {
        try {
            // Email the user
            mailService.sendAppointmentConfirmation(appointmentMapper.toDto(event));

            // Send a message to the notification service
            rabbitTemplate.convertAndSend("notification-exchange", "notification-queue", event);
        } catch (AmqpException e) {
            String eMessage = "Failed to send message to notification service: " + e.getMessage();
            logger.error(eMessage);
        }
    }
}
