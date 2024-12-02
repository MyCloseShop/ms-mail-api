package com.etna.gpe.mycloseshop.ms_mail_api.services.mail;

import com.etna.gpe.mycloseshop.ms_mail_api.dto.appointment.AppointmentDto;
import org.slf4j.Logger;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import static org.slf4j.LoggerFactory.getLogger;

@Service
public class MailServiceImpl implements IMailService {
    private static final Logger LOGGER = getLogger(MailServiceImpl.class);

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String from;

    public MailServiceImpl(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @Override
    public void sendAppointmentConfirmation(AppointmentDto appointment) {
        try {
            LOGGER.info("Sending appointment confirmation email to {}", appointment.client().email());


            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(appointment.client().email());
            message.setSubject("Appointment Confirmation");
            message.setText(
                    "Your appointment has been scheduled for " + appointment.date() + " at " + appointment.startTime()
            );

            mailSender.send(message);
        } catch (MailException e) {
            LOGGER.error("An error occurred while sending the appointment confirmation email", e);
        }
    }
}
