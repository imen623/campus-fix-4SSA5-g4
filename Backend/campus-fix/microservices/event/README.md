# Event Service - Campus-Fix

Le microservice **Event Service** est un composant de la plateforme universitaire microservices **Campus-Fix**. Il assure la gestion complète du cycle de vie des événements organisés sur le campus (ateliers, conférences, hackathons) ainsi que la gestion des inscriptions/participations des utilisateurs.

---

## 🛠️ Stack Technique

- **Java** : 17+
- **Framework** : Spring Boot 4.2.0
- **Cloud & Microservices** : Spring Cloud 2026.0.0
  - **Service Discovery** : Netflix Eureka Client (`@EnableDiscoveryClient`)
  - **Communication Synchrone** : Spring Cloud OpenFeign (`RoomResourceClient` vers le service `room-resource`)
  - **Communication Asynchrone** : Spring Boot RabbitMQ (`spring-boot-starter-rabbitmq`, `TopicExchange`, JSON via `Jackson2JsonMessageConverter`)
- **Persistance** : Spring Data JPA, Hibernate ORM, MySQL Connector/J
- **Sécurité** : Spring Security, serveur de ressources OAuth2 (jetons JWT Keycloak)
- **Validation** : Jakarta Validation (Bean Validation `@Valid`)
- **Documentation API** : Springdoc OpenAPI 3.2.1 / Swagger UI
- **Tests** : JUnit 5, Mockito, Spring WebMvcTest, H2 Database (in-memory pour tests)
- **Conteneurisation** : Docker multi-stage build

---

## 📋 Prérequis

- **Java Development Kit (JDK)** : version 17 ou supérieure
- **Apache Maven** : 3.9+ (ou utilisation du wrapper `mvnw` inclus)
- **MySQL** : instance locale ou conteneurisée sur le port `3306` (base `event_db`)
- **Eureka Server** : sur le port `8761` (non bloquant au démarrage si absent)
- **Room & Resource Service** : sur le port `8086` (requis uniquement si `salleId` est renseigné lors de la création, de la modification, de l'annulation ou de la suppression, avec `room.validation.enabled=true`)
- **RabbitMQ** : instance sur le port `5672` (optionnelle en mode développement)
- **Keycloak** : sur le port `8180`, realm `campus-fix` (requis pour les endpoints protégés, sauf avec `SECURITY_ENABLED=false`)

---

## ⚙️ Configuration & Variables d'Environnement

Le service se configure via le fichier `src/main/resources/application.properties`. Toutes les valeurs critiques sont surchargeables via des variables d'environnement :

| Propriété / Variable | Valeur par défaut | Description |
|---|---|---|
| `server.port` / `SERVER_PORT` | `8085` | Port d'écoute HTTP du microservice |
| `spring.datasource.url` | `jdbc:mysql://localhost:3306/event_db` | URL JDBC de la base de données MySQL |
| `DB_HOST` | `localhost` | Hôte du serveur MySQL |
| `DB_PORT` | `3306` | Port du serveur MySQL |
| `DB_NAME` | `event_db` | Nom de la base de données MySQL |
| `DB_USER` | `root` | Nom d'utilisateur MySQL |
| `DB_PASSWORD` | *(vide)* | Mot de passe MySQL |
| `RABBITMQ_HOST` | `localhost` | Hôte du serveur RabbitMQ |
| `RABBITMQ_PORT` | `5672` | Port AMQP du serveur RabbitMQ |
| `RABBITMQ_USER` | `guest` | Utilisateur RabbitMQ |
| `RABBITMQ_PASSWORD` | `guest` | Mot de passe RabbitMQ |
| `EUREKA_SERVER` | `http://localhost:8761/eureka/` | URL du serveur d'enregistrement Eureka |
| `EUREKA_REGISTER` | `true` | Enregistrement auprès d'Eureka |
| `EUREKA_FETCH` | `true` | Récupération de l'annuaire Eureka |
| `eureka.instance.prefer-ip-address` | `true` | Enregistrement par adresse IP |
| `ROOM_VALIDATION_ENABLED` | `true` | Réservation synchrone de salle via Feign (`room.validation.enabled`) |
| `SECURITY_ENABLED` | `true` | Contrôle des jetons et des rôles (`event.security.enabled`) |
| `KEYCLOAK_ISSUER_URI` | `http://localhost:8180/realms/campus-fix` | Realm Keycloak qui signe les jetons |
| `KEYCLOAK_AUDIENCE` | `campusfix-api` | Audience attendue dans les jetons |
| `spring.profiles.active` | `dev` | Profil Spring actif (`dev`, `prod`, `test`) |

### Comportement non-bloquant au démarrage
- Si le serveur **Eureka** n'est pas lancé, `event` démarre quand même sur le port `8085`.
- Si **Keycloak** n'est pas lancé, `event` démarre et les lectures publiques fonctionnent, mais les endpoints protégés sont inutilisables.
- Si **RabbitMQ** n'est pas accessible lors d'une inscription, l'erreur de publication est journalisée sans faire échouer l'inscription en base.
- Si vous créez un événement **sans `salleId`** (ou avec `ROOM_VALIDATION_ENABLED=false`), le service fonctionne même sans `room-resource`.

---

## 🚀 Lancement du Microservice

### 1. En local avec Maven
```bash
# Compilation du projet
./mvnw clean compile

# Lancement avec le profil par défaut (dev)
./mvnw spring-boot:run

# Lancement sans dépendre de Room & Resource
./mvnw spring-boot:run -Dspring-boot.run.arguments="--room.validation.enabled=false"
```

### 2. Exécution des tests
```bash
./mvnw clean test
```
*Les tests s'exécutent de façon totalement isolée et autonome grâce à la base de données mémoire H2 et aux mocks Mockito.*

### 3. Exécution avec Docker Compose
`docker-compose.yml` lance Event, sa propre base MySQL et RabbitMQ. Eureka, la Gateway, Keycloak et `room-resource` restent lancés sur le PC. Le port `8085` doit être libre.

```powershell
$env:EVENT_DB_PASSWORD = Read-Host "Mot de passe pour la base"
docker compose up -d --build
docker compose ps
```

- Le mot de passe n'est écrit dans aucun fichier. Il est enregistré dans la base au premier lancement : réutiliser le même ensuite.
- Les données sont conservées dans des volumes. `docker compose down` arrête tout sans les effacer.
- Interface de RabbitMQ : [http://localhost:15672](http://localhost:15672).

---

## 📖 Documentation Interactive Swagger / OpenAPI

Une fois le service démarré, accédez à la documentation interactive :
- **Swagger UI direct** : [http://localhost:8085/swagger-ui.html](http://localhost:8085/swagger-ui.html)
- **Spécification OpenAPI JSON** : [http://localhost:8085/v3/api-docs](http://localhost:8085/v3/api-docs)
- **Via le portail unifié API Gateway** : [http://localhost:8089/swagger-ui.html](http://localhost:8089/swagger-ui.html) (définition `Event` sur `/event/v3/api-docs` ; la Gateway demande un jeton, un navigateur seul reçoit donc `401`)

---

## 📌 Tableau des Endpoints REST

Préfixe de base de l'API : `/api/events` (ou `http://localhost:8089/event/api/events` via la Gateway).

| Méthode | Endpoint | Description | Codes HTTP retournés |
|---|---|---|---|
| `POST` | `/api/events` | Créer un événement (statut initial `BROUILLON`) et réserver la salle si `salleId` est fourni | **201** Created *(avec header `Location`)*, **400** Bad Request, **409** Conflict, **503** Service Unavailable |
| `GET` | `/api/events` | Lister les événements (filtre optionnel `?statut=`) | **200** OK |
| `GET` | `/api/events/{id}` | Récupérer les détails d'un événement par son identifiant | **200** OK, **404** Not Found |
| `PUT` | `/api/events/{id}` | Modifier un événement existant (refusé si `TERMINE` ou `ANNULE`) ; si la salle ou les dates changent, la réservation est remplacée | **200** OK, **400** Bad Request, **404** Not Found, **409** Conflict, **503** Service Unavailable |
| `DELETE` | `/api/events/{id}` | Supprimer définitivement un événement et libérer la salle réservée | **204** No Content, **404** Not Found, **503** Service Unavailable |
| `PATCH` | `/api/events/{id}/publish` | Publier un événement (passage au statut `PUBLIE`) | **200** OK, **404** Not Found, **409** Conflict |
| `PATCH` | `/api/events/{id}/cancel` | Annuler un événement (passage au statut `ANNULE`) et libérer la salle réservée | **200** OK, **404** Not Found, **409** Conflict, **503** Service Unavailable |
| `POST` | `/api/events/{id}/registrations` | Inscrire un utilisateur à un événement | **201** Created *(avec header `Location`)*, **400** Bad Request, **404** Not Found, **409** Conflict |
| `DELETE` | `/api/events/{id}/registrations/{utilisateurId}` | Annuler l'inscription d'un utilisateur à un événement | **204** No Content, **404** Not Found |
| `GET` | `/api/events/{id}/registrations` | Lister toutes les participations liées à un événement | **200** OK, **404** Not Found |
| `GET` | `/api/events/users/{utilisateurId}/registrations` | Lister toutes les participations d'un utilisateur | **200** OK |

---

## 🔐 Sécurité

Event valide les jetons JWT de Keycloak et contrôle les rôles :

| Action | Accès |
|---|---|
| Lister et consulter les événements | Public *(un jeton reste demandé via la Gateway)* |
| Créer, modifier, supprimer, publier, annuler un événement | `RESPONSABLE_EVENEMENT` ou `ADMIN` |
| S'inscrire, se désinscrire | `ETUDIANT` ou `ADMIN` |
| Consulter les inscriptions | Tout utilisateur connecté |

Sans jeton valide, un endpoint protégé répond `401` ; avec un rôle insuffisant, `403`. `SECURITY_ENABLED=false` désactive ces contrôles pour le développement.

Détails et commande pour obtenir un jeton : [`docs/SECURITY_EVENT.md`](docs/SECURITY_EVENT.md).

---

## 🧩 Règles Métier Implémentées

1. **Cycle de vie des événements** :
   - À la création, l'événement est automatiquement au statut `BROUILLON`.
   - On ne peut pas modifier un événement déjà au statut `TERMINE` ou `ANNULE` (`409 Conflict`).
   - On ne peut pas publier un événement au statut `ANNULE` ou `TERMINE` (`409 Conflict`), ni annuler un événement `TERMINE` (`409 Conflict`).
   - Si `salleId` est renseigné lors de la création, une réservation est créée auprès du service `room-resource` (en cas de refus ou d'indisponibilité, la création est annulée par rollback transactionnel). À l'annulation de l'événement, les réservations actives associées sont annulées.
   - Si la salle ou les dates changent, la nouvelle réservation est créée puis l'ancienne est annulée. Si la nouvelle salle est refusée, la modification est annulée. La nouvelle réservation est au statut `EN_ATTENTE` : elle doit être confirmée dans `room-resource`.
   - Cas particulier : même salle et créneau qui chevauche une réservation déjà confirmée. L'ancienne est alors libérée d'abord ; en cas de refus, elle est recréée au statut `EN_ATTENTE`.
   - À la suppression d'un événement avec salle, ses réservations sont annulées. Si `room-resource` est arrêté, la suppression est refusée (`503`) et l'événement est conservé.

2. **Inscriptions aux événements** :
   - On ne peut s'inscrire qu'à un événement au statut `PUBLIE` (`409 Conflict` sinon).
   - L'inscription est refusée si la capacité maximale (`capaciteMax`) est atteinte (nombre d'inscrits au statut `INSCRIT` >= `capaciteMax`, `409 Conflict`).
   - La double inscription d'un même utilisateur est strictement interdite (`409 Conflict`).
   - Si un utilisateur préalablement annulé se réinscrit, son statut repasse à `INSCRIT` et sa date de participation est actualisée.

3. **Format des erreurs** : toutes les erreurs métier et de validation suivent le format **Problem Details** (`application/problem+json`) : `title`, `status`, `detail`, `instance`. Une erreur de validation ajoute `errors`, avec le message de chaque champ refusé.

---

## 📡 Communications Inter-Services

### 1. Communication Synchrone (OpenFeign)
- **Client** : `RoomResourceClient` (encapsulé dans `RoomResourceServiceValidator`)
- **Cible** : Service `room-resource` enregistré sous Eureka
- **Endpoints appelés** :
  - `GET /api/reservations/disponibilite`
  - `POST /api/reservations`
  - `GET /api/reservations?eventId={id}`
  - `DELETE /api/reservations/{id}`
- **Gestion des pannes** :
  - `404` $\rightarrow$ `400 Bad Request` (`"Salle introuvable : ..."`)
  - `409` ou salle indisponible $\rightarrow$ `409 Conflict`
  - `400` $\rightarrow$ `400 Bad Request`
  - Service indisponible / timeout $\rightarrow$ `503 Service Unavailable`

### 2. Communication Asynchrone (RabbitMQ)
- **Déclenchement** : À chaque inscription créée ou réactivée.
- **Exchange** : Topic `campusfix.events`
- **Routing Key** : `event.registration.created`
- **Payload JSON** :
  ```json
  {
    "eventId": 1,
    "utilisateurId": 101,
    "dateParticipation": "2026-11-19T21:00:00",
    "titre": "Hackathon Campus-Fix 2026"
  }
  ```
- **Résilience** : La publication est encapsulée pour journaliser l'incident sans faire échouer l'inscription si le broker RabbitMQ est temporairement indisponible.

---

## 🧪 Données de Test (CommandLineRunner)

Sous le profil `dev` (actif par défaut), la classe `DevDataLoader` insère automatiquement au premier démarrage 3 événements de démonstration si la table `evenements` est vide :
1. **Hackathon Campus-Fix 2026** (statut `PUBLIE`, capacité 50, `salleId` 101)
2. **Atelier Spring Boot & Microservices** (statut `BROUILLON`, capacité 30, `salleId` 102)
3. **Conférence Cybersécurité & Cloud** (statut `PUBLIE`, capacité 100, `salleId` 201)

---

## 📂 Collections de Requêtes et Scénarios

- [`event-requests.http`](event-requests.http) : collection compatible IntelliJ HTTP Client (cas nominal + cas d'erreur par endpoint, en direct sur `http://localhost:8085`).
- [`docs/postman/event-via-gateway.postman_collection.json`](docs/postman/event-via-gateway.postman_collection.json) : collection Postman utilisant la Gateway (`http://localhost:8089/event/api/events`).
- [`docs/SECURITY_EVENT.md`](docs/SECURITY_EVENT.md) : rôles par endpoint, configuration Keycloak et obtention d'un jeton.
- [`docs/SCENARIO_TEST_EVENT.md`](docs/SCENARIO_TEST_EVENT.md) : scénario complet de démonstration pas à pas via la Gateway.
