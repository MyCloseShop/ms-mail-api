package com.etna.gpe.mycloseshop.ms_mail_api.services.mail;

import com.etna.gpe.mycloseshop.ms_mail_api.dto.appointment.AppointmentDto;
import org.slf4j.Logger;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.mail.javamail.MimeMessageHelper;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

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


            String dateStr = appointment.date(); // "2025-05-18"
            String startTime = appointment.startTime(); // "14:00"

            LocalDate date = LocalDate.parse(dateStr);

            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.FRENCH);
            String formattedDate = date.format(formatter) + " à " + startTime;


            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true);

            helper.setFrom(from);
            helper.setTo(appointment.client().email());
            helper.setSubject("Appointment Confirmation");
            helper.setText(
                    "Votre rendez-vous a été confirmé pour le " + formattedDate + ".<br>" +
                            "Détails du rendez-vous :<br>" +
                            "Service : " + appointment.service().name() + "<br>" +
                            "Description : " + appointment.service().description() + "<br>" +
                            "Adresse : " + appointment.shop().shopAddress() + "<br>" +
                            "Nom du magasin : " + appointment.shop().shopName() + "<br><br>" +
                            "Merci de votre confiance !",
                    true // true = HTML
            );


            // Génération du contenu ICS
            String icsContent = generateICSContent(appointment);
            helper.addAttachment("appointment.ics", new ByteArrayResource(icsContent.getBytes()), "text/calendar");

            mailSender.send(message);
        } catch (MailException | MessagingException e) {
            LOGGER.error("An error occurred while sending the appointment confirmation email", e);
        }
    }

    private String generateICSContent(AppointmentDto appointment) {
        return "BEGIN:VCALENDAR\n" +
                "VERSION:2.0\n" +
                "PRODID:-//MyCloseShop//Appointment//EN\n" +
                "BEGIN:VEVENT\n" +
                "UID:" + appointment.id() + "\n" +
                "DTSTAMP:" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss")) + "\n" +
                "DTSTART:" + appointment.date().replace("-", "") + "T" + appointment.startTime().replace(":", "") + "00\n" +
                "DTEND:" + appointment.date().replace("-", "") + "T" + appointment.endTime().replace(":", "") + "00\n" +
                "SUMMARY:" + appointment.service().name() + "\n" +
                "DESCRIPTION:" + appointment.service().description() + "\n" +
                "LOCATION:" + appointment.shop().shopAddress() + "\n" +
                "ORGANIZER:" + appointment.shop().shopName() + "\n" +
                "END:VEVENT\n" +
                "END:VCALENDAR";
    }

}
