package com.etna.gpe.mycloseshop.ms_mail_api.services.user;

import com.etna.gpe.mycloseshop.ms_mail_api.dto.user.UserInfoDto;
import com.etna.gpe.mycloseshop.ms_mail_api.dto.user.UserInfoRequestDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Service
@Slf4j
public class UserServiceImpl implements IUserService {

    // Durée de validité du cache en millisecondes (5 minutes)
    private static final long CACHE_EXPIRY = 300000;
    private final RabbitTemplate rabbitTemplate;
    private final TopicExchange userExchange;
    // Map qui stocke les futures en attente indexés par correlationId
    private final Map<String, CompletableFuture<UserInfoDto>> pendingRequests = new ConcurrentHashMap<>();

    // Cache pour stocker les infos utilisateur récupérées précédemment
    private final Map<String, UserInfoDto> userCache = new ConcurrentHashMap<>();
    // Map pour stocker les timestamps d'insertion dans le cache
    private final Map<String, Long> cacheTimestamps = new ConcurrentHashMap<>();

    @Value("${rabbitmq.routing-keys.get.info}")
    private String userGetInfoRoutingKey;

    @Value("${rabbitmq.timeout.user-request:60}")
    private int userRequestTimeoutSeconds;

    public UserServiceImpl(RabbitTemplate rabbitTemplate, TopicExchange userExchange) {
        this.rabbitTemplate = rabbitTemplate;
        this.userExchange = userExchange;
    }

    @Override
    public CompletableFuture<UserInfoDto> getUserInfo(String userId) {
        if (userId == null || userId.isBlank()) {
            log.error("Impossible de récupérer les informations utilisateur: userId est null ou vide");
            CompletableFuture<UserInfoDto> errorFuture = new CompletableFuture<>();
            errorFuture.completeExceptionally(new IllegalArgumentException("userId ne peut pas être null ou vide"));
            return errorFuture;
        }

        log.debug("Demande d'informations pour l'utilisateur avec ID: {}", userId);

        // Vérifier d'abord dans le cache
        UserInfoDto cachedUser = checkCache(userId);
        if (cachedUser != null) {
            log.debug("Informations utilisateur trouvées dans le cache pour ID: {}", userId);
            return CompletableFuture.completedFuture(cachedUser);
        }

        // Si pas dans le cache, faire une requête asynchrone
        String correlationId = UUID.randomUUID().toString();
        CompletableFuture<UserInfoDto> future = new CompletableFuture<>();

        // Stocker le future pour le retrouver quand la réponse arrivera
        pendingRequests.put(correlationId, future);

        // Créer la requête et l'envoyer
        UserInfoRequestDto request = UserInfoRequestDto.builder()
                .userId(userId)
                .correlationId(correlationId)
                .build();

        log.info("Envoi d'une requête utilisateur - userId: {}, correlationId: {}", userId, correlationId);

        try {
            rabbitTemplate.convertAndSend(
                    userExchange.getName(),
                    userGetInfoRoutingKey,
                    request
            );
        } catch (Exception e) {
            log.error("Erreur lors de l'envoi de la requête utilisateur: {}", e.getMessage(), e);
            pendingRequests.remove(correlationId);
            future.completeExceptionally(e);
            return future;
        }

        // Ajouter un timeout pour ne pas bloquer indéfiniment
        scheduleFutureTimeout(correlationId, userRequestTimeoutSeconds);

        return future;
    }

    @Override
    public void handleUserInfoResponse(UserInfoDto userInfo) {
        if (userInfo == null || userInfo.getCorrelationId() == null) {
            log.warn("Réponse utilisateur invalide reçue: {}", userInfo);
            return;
        }

        log.info("Réponse utilisateur reçue pour correlationId: {}", userInfo.getCorrelationId());

        // Stocker dans le cache
        addToCache(userInfo);

        // Compléter le future correspondant s'il existe
        CompletableFuture<UserInfoDto> future = pendingRequests.remove(userInfo.getCorrelationId());
        if (future != null && !future.isDone()) {
            future.complete(userInfo);
            log.debug("Future complété avec succès pour correlationId: {}", userInfo.getCorrelationId());
        } else {
            log.warn("Aucune requête en attente trouvée pour correlationId: {} ou future déjà complété",
                    userInfo.getCorrelationId());
        }
    }

    private UserInfoDto checkCache(String userId) {
        UserInfoDto cachedUser = userCache.get(userId);
        if (cachedUser == null) {
            return null;
        }

        // Vérifier si le cache est encore valide
        Long timestamp = cacheTimestamps.get(userId);
        if (timestamp == null || (System.currentTimeMillis() - timestamp > CACHE_EXPIRY)) {
            // Cache expiré
            log.debug("Cache expiré pour l'utilisateur: {}", userId);
            userCache.remove(userId);
            cacheTimestamps.remove(userId);
            return null;
        }

        return cachedUser;
    }

    private void addToCache(UserInfoDto userInfo) {
        if (userInfo != null && userInfo.getId() != null) {
            userCache.put(userInfo.getId(), userInfo);
            cacheTimestamps.put(userInfo.getId(), System.currentTimeMillis());
            log.debug("Informations utilisateur ajoutées au cache pour ID: {}", userInfo.getId());
        }
    }

    private void scheduleFutureTimeout(String correlationId, int timeoutSeconds) {
        CompletableFuture.runAsync(() -> {
            try {
                TimeUnit.SECONDS.sleep(timeoutSeconds);
                CompletableFuture<UserInfoDto> future = pendingRequests.remove(correlationId);
                if (future != null && !future.isDone()) {
                    log.warn("Timeout de {} secondes atteint pour correlationId: {}", timeoutSeconds, correlationId);
                    future.completeExceptionally(
                            new RuntimeException("Timeout de " + timeoutSeconds + " secondes attendant la réponse utilisateur pour correlationId: " + correlationId));
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.error("Thread de timeout interrompu pour correlationId: {}", correlationId, e);
            }
        });
    }
}
