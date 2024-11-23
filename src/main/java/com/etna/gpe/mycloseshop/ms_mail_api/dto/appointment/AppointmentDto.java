package com.etna.gpe.mycloseshop.ms_mail_api.dto.appointment;

import com.etna.gpe.mycloseshop.ms_mail_api.dto.service.ServiceDto;
import com.etna.gpe.mycloseshop.ms_mail_api.dto.shop.ShopDto;
import com.etna.gpe.mycloseshop.ms_mail_api.dto.user.UserDto;
import lombok.Builder;

@Builder(toBuilder = true)
public record AppointmentDto(
        String id,
        ShopDto shop,
        ServiceDto service,
        UserDto client,
        String date,
        String startTime,
        String endTime,
        String status
) {
}
