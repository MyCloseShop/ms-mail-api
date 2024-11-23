package com.etna.gpe.mycloseshop.ms_mail_api.dto.service;

import lombok.Builder;

@Builder(toBuilder = true)
public record ServiceDto(
        String id,
        String name,
        String description,
        Integer duration,
        String price
) {
}
