package com.etna.gpe.mycloseshop.ms_mail_api.dto.user;

import lombok.Builder;

@Builder(toBuilder = true)
public record UserDto(
        String id,
        String username,
        String email,
        String firstName,
        String lastName,
        String phone
) {
}
