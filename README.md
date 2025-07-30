# MS-Mail-API - Documentation

## Vue d'ensemble

Le microservice **ms-mail-api** est un service de messagerie électronique développé avec Spring Boot 3.3.3 et Java 21.
Il fait partie de l'écosystème MyCloseShop et est responsable de l'envoi d'emails de confirmation de rendez-vous aux
clients.

## Architecture

### Technologies utilisées

- **Java 21**
- **Spring Boot 3.3.3**
- **Spring Boot Starter Mail** - Pour l'envoi d'emails
- **Spring Boot Starter AMQP** - Pour RabbitMQ
- **Spring Boot Starter Validation** - Pour la validation des données
- **RabbitMQ** - Système de messagerie asynchrone
- **MapStruct 1.5.5** - Mapping entre objets
- **Lombok** - Réduction du code boilerplate
- **Jackson** - Sérialisation/désérialisation JSON

### Configuration du serveur

- **Port par défaut**: 8092
- **Profil Spring**: `ms-mail-api`

## Fonctionnalités principales

### 1. Écoute des événements de création de rendez-vous

Le service écoute les événements `AppointmentCreatedEvent` via RabbitMQ et envoie automatiquement des emails de
confirmation aux clients.

### 2. Gestion des informations utilisateur

- Récupération asynchrone des informations utilisateur via RabbitMQ
- Système de retry avec backoff exponentiel
- Gestion des timeouts et des échecs

### 3. Envoi d'emails

- Templates d'emails HTML pour les confirmations de rendez-vous
- Support des pièces jointes (calendrier .ics)
- Configuration SMTP flexible

## Configuration

### Variables d'environnement

#### Serveur

```yaml
SPRING_APP_PORT=8092  # Port du serveur (défaut: 8092)
```

#### RabbitMQ

```yaml
SPRING_RABBITMQ_HOST=localhost        # Hôte RabbitMQ
SPRING_RABBITMQ_PORT=5672            # Port RabbitMQ
SPRING_RABBITMQ_USERNAME=guest       # Nom d'utilisateur
SPRING_RABBITMQ_PASSWORD=guest       # Mot de passe
```

#### Email (SMTP)

```yaml
SPRING_MAIL_HOST=smtp.gmail.com              # Serveur SMTP
SPRING_MAIL_PORT=587                         # Port SMTP
SPRING_MAIL_USERNAME=mycloseshopapp@gmail.com # Email expéditeur
SPRING_MAIL_PASSWORD=kdje_ybxm_ovdq_tvut     # Mot de passe d'application
SPRING_MAIL_PROTOCOL=smtp                    # Protocole
```

### Configuration RabbitMQ

#### Exchanges

- **appointments-exchange**: Exchange pour les événements de rendez-vous
- **user-exchange**: Exchange pour les informations utilisateur

#### Queues

- **appointments-created-queue**: Queue des rendez-vous créés
- **mail-sent-queue**: Queue des emails envoyés
- **sent-info-user-queue**: Queue d'envoi d'informations utilisateur
- **get-info-user-queue**: Queue de récupération d'informations utilisateur

#### Routing Keys

- **appointments.created**: Création de rendez-vous
- **mail.sent**: Email envoyé
- **user.sent.info**: Envoi d'informations utilisateur
- **get.info.user.key**: Récupération d'informations utilisateur

### Configuration des retries

```yaml
rabbitmq:
  timeout:
    user-request: 60  # Timeout en secondes pour les requêtes utilisateur
  retry:
    max-attempts: 10      # Nombre maximum de tentatives
    delay-seconds: 120    # Délai initial entre tentatives
```

## Structure du projet

```
src/main/java/com/etna/gpe/mycloseshop/ms_mail_api/
├── MsMailApiApplication.java           # Classe principale Spring Boot
├── config/
│   ├── mail/                          # Configuration email
│   └── rabbitmq/
│       └── RabbitMQConfig.java        # Configuration RabbitMQ
├── dto/
│   ├── appointment/
│   │   └── AppointmentDto.java        # DTO pour les rendez-vous
│   ├── service/
│   │   └── ServiceDto.java            # DTO pour les services
│   ├── shop/
│   │   └── ShopDto.java               # DTO pour les magasins
│   └── user/
│       ├── UserDto.java               # DTO utilisateur
│       └── UserInfoDto.java           # DTO informations utilisateur
├── events/
│   └── AppointmentCreatedEvent.java   # Événement de création de rendez-vous
├── listeners/
│   ├── appointments/
│   │   ├── IAppointmentListener.java
│   │   └── AppointmentListenerImpl.java
│   └── users/
│       ├── IUserListener.java
│       └── UserListenerImpl.java
├── mappers/
│   └── appointment/
│       └── IAppointmentMapper.java    # Mapper MapStruct
└── services/
    ├── mail/
    │   ├── IMailService.java
    │   └── MailServiceImpl.java       # Service d'envoi d'emails
    └── user/
        ├── IUserService.java
        └── UserServiceImpl.java       # Service utilisateur
```

## Flux de données

### 1. Réception d'un événement de création de rendez-vous

```mermaid
sequenceDiagram
    participant MS as Microservice Appointment
    participant RMQ as RabbitMQ
    participant MSMail as MS-Mail-API
    participant UserMS as User Microservice
    participant SMTP as Serveur SMTP

    MS->>RMQ: AppointmentCreatedEvent
    RMQ->>MSMail: Queue: appointments-created-queue
    MSMail->>RMQ: Demande info utilisateur
    RMQ->>UserMS: Queue: get-info-user-queue
    UserMS->>RMQ: Réponse info utilisateur
    RMQ->>MSMail: Queue: sent-info-user-queue
    MSMail->>SMTP: Envoi email confirmation
    MSMail->>RMQ: Événement mail envoyé
```

### 2. Gestion des erreurs et retry

Le système implémente un mécanisme de retry robuste :

- **Stockage temporaire** des rendez-vous en attente
- **Retry avec backoff exponentiel** (jusqu'à 10 tentatives)
- **Nettoyage automatique** des rendez-vous expirés (toutes les heures)
- **Logging détaillé** pour le débogage

## Modèles de données

### AppointmentCreatedEvent

```java
{
        "id":"uuid",
        "shopName":"Nom du magasin",
        "shopAddress":"Adresse du magasin",
        "serviceName":"Nom du service",
        "serviceDescription":"Description du service",
        "serviceDuration":60,
        "clientId":"uuid-client",
        "date":"2024-01-15",
        "startTime":"14:30",
        "endTime":"15:30",
        "status":"CONFIRMED"
        }
```

### UserInfoDto

```java
{
        "id":"uuid",
        "firstName":"Jean",
        "lastName":"Dupont",
        "email":"jean.dupont@email.com",
        "phone":"0123456789",
        "correlationId":"correlation-uuid"
        }
```

## Fonctionnalités détaillées

### Service d'envoi d'emails (MailServiceImpl)

**Fonctionnalités :**

- Envoi d'emails HTML formatés
- Génération automatique de fichiers calendrier (.ics)
- Support multi-langue (actuellement français)
- Gestion des erreurs d'envoi

**Template d'email :**

- Confirmation de rendez-vous avec détails complets
- Informations du magasin et du service
- Date et heure formatées
- Fichier calendrier en pièce jointe

### Système de retry et gestion des pannes

**Caractéristiques :**

- **PendingAppointment** : Structure pour suivre les tentatives
- **Nettoyage automatique** : Suppression des rendez-vous expirés
- **Logging complet** : Traçabilité de chaque tentative
- **Backoff exponentiel** : Délai croissant entre les tentatives

## Monitoring et logging

### Niveaux de log configurés

```yaml
logging:
  level:
    org.springframework: DEBUG
    com.etna.gpe.mycloseshop: DEBUG
    slf4j: DEBUG
    org.springframework.security: DEBUG
```

### Métriques importantes à surveiller

- Nombre d'emails envoyés avec succès
- Taux d'échec des envois d'emails
- Délais de récupération des informations utilisateur
- Nombre de tentatives de retry

## Déploiement

### Docker

Le projet inclut un `Dockerfile` et un `compose.yaml` pour le déploiement containerisé.

### Scripts disponibles

- `scripts/build-push-docker.sh` : Construction et push de l'image Docker
- `scripts/start.sh` : Démarrage du service
- `scripts/rename-executable.sh` : Utilitaire de renommage

### Construction du projet

```bash
mvn clean package
java -jar target/ms-mail-api-0.0.1-SNAPSHOT.jar
```

## Dépendances externes

### Services requis

1. **RabbitMQ** : Système de messagerie
2. **Serveur SMTP** : Pour l'envoi d'emails (Gmail par défaut)
3. **Microservice utilisateur** : Pour récupérer les informations client

### Intégration avec l'écosystème MyCloseShop

- **common-api** : Bibliothèque partagée (version 0.0.1-SNAPSHOT)
- **Microservice de rendez-vous** : Source des événements
- **Microservice utilisateur** : Fournisseur d'informations client

## Sécurité

### Configuration email

- Utilisation de mots de passe d'application Gmail
- Configuration SMTP sécurisée (port 587 avec STARTTLS)
- Validation des données d'entrée

### RabbitMQ

- Authentification par nom d'utilisateur/mot de passe
- Isolation des queues par fonction métier

## Évolutions possibles

1. **Templates d'emails** : Système de templates configurables
2. **Multi-langue** : Support de plusieurs langues
3. **Notifications SMS** : Extension vers d'autres canaux
4. **Métriques avancées** : Dashboard de monitoring
5. **Cache** : Mise en cache des informations utilisateur
6. **Circuit breaker** : Protection contre les pannes en cascade

## Tests

Le projet inclut des tests unitaires :

- `MsMailApiApplicationTests.java` : Tests d'intégration Spring Boot
- `AppointmentMapperTest.java` : Tests des mappers MapStruct

## Contact et support

Pour toute question ou problème concernant ce microservice, veuillez consulter les logs de l'application ou contacter l'
équipe de développement MyCloseShop.
