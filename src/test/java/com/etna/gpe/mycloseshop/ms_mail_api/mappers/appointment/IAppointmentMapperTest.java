package com.etna.gpe.mycloseshop.ms_mail_api.mappers.appointment;

import com.etna.gpe.mycloseshop.ms_mail_api.dto.appointment.AppointmentDto;
import com.etna.gpe.mycloseshop.ms_mail_api.events.AppointmentCreatedEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;


class IAppointmentMapperTest {

    private static AppointmentCreatedEvent event;
    private IAppointmentMapper iAppointmentMapper;

    @BeforeAll
    static void setUp() {
        event = new AppointmentCreatedEvent();
        event.setId("id");
        event.setShopName("shopName");
        event.setShopAddress("shopAddress");
        event.setServiceName("serviceName");
        event.setServiceDuration(30);
        event.setClientEmail("clientEmail");
        event.setClientUsername("clientUsername");
        event.setClientFirstname("clientFirstname");
        event.setClientLastname("clientLastname");
        event.setDate("date");
        event.setStartTime("startTime");
        event.setEndTime("endTime");
        event.setStatus("status");
    }

    @BeforeEach
    void setUpEach() {
        iAppointmentMapper = new IAppointmentMapperImpl();
    }

    @Test
    @DisplayName("Test AppointmentCreatedEvent toDto")
    void testToDto() {
        // Arrange
        // Act
        AppointmentDto appointmentDto = iAppointmentMapper.toDto(event);
        // Assert
        assertNotNull(appointmentDto);
        assertEquals(event.getId(), appointmentDto.id());
        assertEquals(event.getShopName(), appointmentDto.shop().shopName());
        assertEquals(event.getShopAddress(), appointmentDto.shop().shopAddress());
        assertEquals(event.getServiceName(), appointmentDto.service().name());
        assertEquals(event.getServiceDuration(), appointmentDto.service().duration());
        assertEquals(event.getClientEmail(), appointmentDto.client().email());
        assertEquals(event.getClientUsername(), appointmentDto.client().username());
        assertEquals(event.getClientFirstname(), appointmentDto.client().firstName());
        assertEquals(event.getClientLastname(), appointmentDto.client().lastName());
        assertEquals(event.getDate(), appointmentDto.date());
        assertEquals(event.getStartTime(), appointmentDto.startTime());
        assertEquals(event.getEndTime(), appointmentDto.endTime());
        assertEquals(event.getStatus(), appointmentDto.status());
    }
}