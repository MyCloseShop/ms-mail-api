package com.etna.gpe.mycloseshop.ms_mail_api.dto.user;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO pour demander des informations sur un utilisateur
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserInfoRequestDto {
    private String userId;
    // Identifiant unique pour suivre la corrélation entre la demande et la réponse
    private String correlationId;
}
