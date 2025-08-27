package com.etna.gpe.mycloseshop.ms_mail_api.listeners.appointments;

import com.etna.gpe.mycloseshop.ms_mail_api.events.AppointmentCreatedEvent;

public interface IAppointmentListener {
    void onAppointmentCreated(AppointmentCreatedEvent event);

    void onAppointmentPaid(AppointmentCreatedEvent event);
}
