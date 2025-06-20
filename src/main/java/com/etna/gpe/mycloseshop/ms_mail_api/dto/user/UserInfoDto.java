package com.etna.gpe.mycloseshop.ms_mail_api.dto.user;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserInfoDto {
    private String id;
    private String firstName;
    private String lastName;
    private String email;
    private String phone;
    // Identifiant de corrélation pour associer cette réponse à la demande initiale
    private String correlationId;
}
