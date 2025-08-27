package com.etna.gpe.mycloseshop.ms_mail_api.dto.appointment;

import com.etna.gpe.mycloseshop.ms_mail_api.dto.service.ServiceDto;
import com.etna.gpe.mycloseshop.ms_mail_api.dto.shop.ShopDto;
import com.etna.gpe.mycloseshop.ms_mail_api.dto.user.UserDto;
import com.etna.gpe.mycloseshop.ms_mail_api.dto.user.UserInfoDto;
import lombok.Builder;

@Builder(toBuilder = true)
public record AppointmentDto(
        String id,
        ShopDto shop,
        String quoteId,
        ServiceDto service,
        UserDto client,
        String date,
        String startTime,
        String endTime,
        String status
) {
    /**
     * Met à jour les informations du client dans le rendez-vous avec les données reçues du service utilisateur.
     * Étant donné que AppointmentDto est un record (immuable), cette méthode retourne une nouvelle instance
     * avec les données utilisateur mises à jour.
     *
     * @param userInfo Les informations utilisateur reçues du service utilisateur
     * @return Un nouvel AppointmentDto avec les informations utilisateur mises à jour
     */
    public AppointmentDto updateWithUserInfo(UserInfoDto userInfo) {
        if (userInfo == null) {
            return this;
        }

        // Créer un nouveau UserDto avec les informations actualisées
        UserDto updatedClient = UserDto.builder()
                .id(userInfo.getId())
                .firstName(userInfo.getFirstName())
                .lastName(userInfo.getLastName())
                .email(userInfo.getEmail())
                .phone(userInfo.getPhone())
                // Conserver le username s'il existe déjà
                .username(client() != null ? client().username() : null)
                .build();

        // Retourner une nouvelle instance d'AppointmentDto avec le client mis à jour
        return toBuilder().client(updatedClient).build();
    }
}
