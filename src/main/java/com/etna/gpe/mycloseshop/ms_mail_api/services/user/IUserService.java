package com.etna.gpe.mycloseshop.ms_mail_api.services.user;

import com.etna.gpe.mycloseshop.ms_mail_api.dto.user.UserInfoDto;

import java.util.concurrent.CompletableFuture;

public interface IUserService {
    /**
     * Récupère les informations d'un utilisateur de manière asynchrone.
     * Cette méthode envoie une requête sur la queue get-info-user-queue
     * et renvoie un CompletableFuture qui sera complété lorsque la réponse
     * arrivera sur la queue sent-info-user-queue.
     *
     * @param userId L'identifiant de l'utilisateur
     * @return Un CompletableFuture contenant les informations de l'utilisateur
     */
    CompletableFuture<UserInfoDto> getUserInfo(String userId);

    /**
     * Méthode appelée lorsqu'une réponse avec les informations utilisateur
     * est reçue sur la queue sent-info-user-queue.
     *
     * @param userInfo Les informations de l'utilisateur reçues
     */
    void handleUserInfoResponse(UserInfoDto userInfo);
}
