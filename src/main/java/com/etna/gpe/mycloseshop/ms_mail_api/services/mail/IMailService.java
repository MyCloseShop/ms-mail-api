package com.etna.gpe.mycloseshop.ms_mail_api.services.mail;

import com.etna.gpe.mycloseshop.ms_mail_api.dto.appointment.AppointmentDto;

public interface IMailService {
    void sendAppointmentConfirmation(AppointmentDto appointment);
}
