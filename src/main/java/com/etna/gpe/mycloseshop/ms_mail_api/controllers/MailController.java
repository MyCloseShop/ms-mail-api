package com.etna.gpe.mycloseshop.ms_mail_api.controllers;

import com.etna.gpe.mycloseshop.ms_mail_api.dto.appointment.AppointmentDto;
import com.etna.gpe.mycloseshop.ms_mail_api.services.mail.IMailService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/mail")
public class MailController {

    private final IMailService mailService;

    public MailController(IMailService mailService) {
        this.mailService = mailService;
    }

    @PostMapping("/send-confirmation")
    public ResponseEntity<String> sendAppointmentConfirmation(@RequestBody AppointmentDto appointment) {
        mailService.sendAppointmentConfirmation(appointment);
        return ResponseEntity.ok("Appointment confirmation email sent.");
    }
}
