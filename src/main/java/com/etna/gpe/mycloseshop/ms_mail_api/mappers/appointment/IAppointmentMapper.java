package com.etna.gpe.mycloseshop.ms_mail_api.mappers.appointment;

import com.etna.gpe.mycloseshop.ms_mail_api.dto.appointment.AppointmentDto;
import com.etna.gpe.mycloseshop.ms_mail_api.events.AppointmentCreatedEvent;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface IAppointmentMapper {
    @Mapping(target = "shop.shopAddress", source = "shopAddress")
    @Mapping(target = "shop.shopName", source = "shopName")
    @Mapping(target = "service.duration", source = "serviceDuration")
    @Mapping(target = "service.name", source = "serviceName")
    @Mapping(target = "service.description", source = "serviceDescription")
    @Mapping(target = "client.email", source = "clientEmail")
    @Mapping(target = "client.username", source = "clientUsername")
    @Mapping(target = "client.firstName", source = "clientFirstname")
    @Mapping(target = "client.lastName", source = "clientLastname")
    AppointmentDto toDto(AppointmentCreatedEvent event);
}
