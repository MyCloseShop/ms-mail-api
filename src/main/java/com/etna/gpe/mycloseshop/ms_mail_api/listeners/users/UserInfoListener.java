package com.etna.gpe.mycloseshop.ms_mail_api.listeners.users;

import com.etna.gpe.mycloseshop.ms_mail_api.dto.user.UserInfoDto;
import com.etna.gpe.mycloseshop.ms_mail_api.services.user.IUserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class UserInfoListener {

    private final IUserService userService;

    @RabbitListener(queues = "${rabbitmq.queues.user.sent.info}")
    public void receiveUserInfo(UserInfoDto userInfo) {
        log.info("Received user information for correlationId: {}", userInfo.getCorrelationId());

        try {
            // Transférer les informations au service utilisateur qui complètera le CompletableFuture associé
            userService.handleUserInfoResponse(userInfo);
            log.info("Successfully processed user information for user: {}", userInfo.getEmail());
        } catch (Exception e) {
            log.error("Error processing user information", e);
        }
    }
}
