# Event Service - Campus-Fix

Le microservice **Event Service** est un composant central de la plateforme universitaire microservices **Campus-Fix**. Il assure la gestion complète du cycle de vie des événements organisés sur le campus (ateliers, conférences, hackathons, réunions de clubs) ainsi que la gestion des inscriptions/participations des utilisateurs.

---

## 🛠️ Stack Technique

- **Java** : 17+
- **Framework** : Spring Boot 4.1.2
- **Cloud & Microservices** : Spring Cloud 2025.1.4 (Oakwood)
  - **Service Discovery** : Netflix Eureka Client (`@EnableDiscoveryClient`)
  - **Communication Synchrone** : Spring Cloud OpenFeign (`ClubClient`)
  - **Communication Asynchrone** : Spring Boot AMQP / RabbitMQ (`TopicExchange`, JSON via `Jackson2JsonMessageConverter`)
- **Persistance** : Spring Data JPA, Hibernate ORM, MySQL Connector/J
- **Validation** : Jakarta Validation (Bean Validation `@Valid`)
- **Documentation API** : Springdoc OpenAPI 3 / Swagger UI
- **Tests** : JUnit 5, Mockito, Spring WebMvcTest, H2 Database (in-memory pour tests)
- **Conteneurisation** : Docker multi-stage build

---

## 📋 Prérequis

- **Java Development Kit (JDK)** : version 17 ou supérieure
- **Apache Maven** : 3.9+ (ou utilisation du wrapper `mvnw` inclus)
- **MySQL** : instance locale ou conteneurisée sur le port `3306` (base `event_db`)
- **RabbitMQ** : instance sur le port `5672` (optionnelle en mode développement)
- **Eureka Server** : sur le port `8761` (optionnel en mode développement)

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
| `EUREKA_SERVER` | `http://localhost:8761/eureka` | URL du serveur d'enregistrement Eureka |
| `EUREKA_REGISTER` | `false` (dev) / `true` (prod) | Enregistrement auprès d'Eureka |
| `EUREKA_FETCH` | `false` (dev) / `true` (prod) | Récupération de la registry Eureka |
| `EUREKA_ENABLED` | `false` (dev) / `true` (prod) | Activation globale du client Eureka |
| `CLUB_VALIDATION_ENABLED` | `false` (dev) / `true` (prod) | Validation synchrone du Club via Feign (`club.validation.enabled`) |
| `spring.profiles.active` | `dev` | Profil Spring actif (`dev`, `prod`, `test`) |

### Démarrage non-bloquant en développement
Par défaut (profil `dev` défini dans `application-dev.properties`), Eureka, RabbitMQ et la validation distante du Club Service sont configurés de façon **non-bloquante** :
- Le service démarre même si Eureka n'est pas actif (`eureka.client.enabled=false`).
- La validation synchrone du club via Feign est désactivée en `dev` (`club.validation.enabled=false`) pour permettre le test de `POST /api/events` sans le Club Service ; passez `CLUB_VALIDATION_ENABLED=true` ou lancez avec le profil `prod` pour l'activer.
- Si RabbitMQ n'est pas accessible lors d'une inscription, l'erreur de publication est journalisée sans faire échouer la transaction métier de l'utilisateur.

---

## 🚀 Lancement du Microservice

### 1. En local avec Maven
```bash
# Compilation du projet
./mvnw clean compile

# Lancement avec le profil par défaut (dev)
./mvnw spring-boot:run

# Lancement avec profil prod (Eureka et RabbitMQ actifs)
./mvnw spring-boot:run -Dspring-boot.run.profiles=prod
```

### 2. Exécution des tests
```bash
./mvnw test
```
*Les tests s'exécutent de façon totalement isolée et autonome grâce à la base de données mémoire H2 et aux mocks Mockito.*

### 3. Construction et exécution Docker
```bash
# Construction de l'image multi-stage
docker build -t campusfix-event-service:latest .

# Lancement du conteneur
docker run -d -p 8085:8085 \
  -e DB_HOST=host.docker.internal \
  -e RABBITMQ_HOST=host.docker.internal \
  -e EUREKA_SERVER=http://host.docker.internal:8761/eureka \
  --name event-service campusfix-event-service:latest
```

---

## 📖 Documentation Interactive Swagger / OpenAPI

Une fois le service démarré, accédez à la documentation interactive :
- **Swagger UI** : [http://localhost:8085/swagger-ui.html](http://localhost:8085/swagger-ui.html)
- **Spécification OpenAPI JSON** : [http://localhost:8085/v3/api-docs](http://localhost:8085/v3/api-docs)

---

## 📌 Tableau des Endpoints REST

Préfixe de base de l'API : `/api/events`

| Méthode | Endpoint | Description | Codes HTTP retournés |
|---|---|---|---|
| `POST` | `/api/events` | Créer un événement (statut initial `BROUILLON`) après validation du club | **201** Created *(avec header `Location`)*, **400** Bad Request |
| `GET` | `/api/events` | Lister les événements (filtres optionnels `?clubId=&statut=`) | **200** OK |
| `GET` | `/api/events/{id}` | Récupérer les détails d'un événement par son identifiant | **200** OK, **404** Not Found |
| `PUT` | `/api/events/{id}` | Modifier un événement existant (refusé si `TERMINE` ou `ANNULE`) | **200** OK, **400** Bad Request, **404** Not Found, **409** Conflict |
| `DELETE` | `/api/events/{id}` | Supprimer définitivement un événement | **204** No Content, **404** Not Found |
| `PATCH` | `/api/events/{id}/publish` | Publier un événement (passage au statut `PUBLIE`) | **200** OK, **404** Not Found, **409** Conflict |
| `PATCH` | `/api/events/{id}/cancel` | Annuler un événement (passage au statut `ANNULE`) | **200** OK, **404** Not Found, **409** Conflict |
| `POST` | `/api/events/{id}/registrations` | Inscrire un utilisateur à un événement | **201** Created *(avec header `Location`)*, **400** Bad Request, **404** Not Found, **409** Conflict |
| `DELETE` | `/api/events/{id}/registrations/{utilisateurId}` | Annuler l'inscription d'un utilisateur à un événement | **204** No Content, **404** Not Found |
| `GET` | `/api/events/{id}/registrations` | Lister toutes les participations liées à un événement | **200** OK, **404** Not Found |
| `GET` | `/api/events/users/{utilisateurId}/registrations` | Lister toutes les participations d'un utilisateur | **200** OK |

---

## 🧩 Règles Métier Implémentées

1. **Cycle de vie des événements** :
   - À la création, l'événement est automatiquement au statut `BROUILLON`.
   - On ne peut modifier ou mettre à jour un événement déjà au statut `TERMINE` ou `ANNULE` (retourne une exception `ConflictException` 409).
   - À la création et à la mise à jour, l'existence du club associé est validée de manière synchrone via le client Feign `ClubClient`.

2. **Inscriptions aux événements** :
   - On ne peut s'inscrire qu'à un événement au statut `PUBLIE` (409 Conflict si statut différent).
   - L'inscription est refusée si la capacité maximale (`capaciteMax`) est atteinte (nombre d'inscrits au statut `INSCRIT` >= `capaciteMax`, 409 Conflict).
   - La double inscription d'un même utilisateur est strictement interdite (409 Conflict).
   - Si un utilisateur préalablement annulé se réinscrit, son statut repasse à `INSCRIT` et sa date de participation est actualisée.

---

## 📡 Communications Inter-Services

### 1. Communication Synchrone (OpenFeign)
- **Client** : `ClubClient`
- **Cible** : Service `club` enregistré sous Eureka
- **Endpoint appelé** : `GET /api/clubs/{id}`
- **Gestion des pannes** :
  - Si le club n'existe pas (404 retourné par le service Club) $\rightarrow$ traduit en `400 Bad Request` ("Le club spécifié n'existe pas").
  - Si le Club Service est indisponible (erreur réseau, 503, timeout) $\rightarrow$ traduit en `503 Service Unavailable` avec message explicite.
  - Aucun accès direct à la base de données du Club Service.

### 2. Communication Asynchrone (RabbitMQ)
- **Déclenchement** : À chaque inscription créée ou validée.
- **Exchange** : Topic `campusfix.events`
- **Routing Key** : `event.registration.created`
- **Payload JSON** :
  ```json
  {
    "eventId": 1,
    "utilisateurId": 101,
    "dateParticipation": "2026-11-19T21:00:00",
    "titre": "Hackathon Innovation Campus-Fix 2026"
  }
  ```
- **Résilience** : La publication est encapsulée pour journaliser l'incident sans faire échouer l'inscription si le broker RabbitMQ est temporairement indisponible.

---

## 🧪 Données de Test (CommandLineRunner)

Sous le profil `dev` (actif par défaut), la classe `DevDataLoader` insère automatiquement au premier démarrage 3 événements de démonstration :
1. **Hackathon Campus-Fix 2026** (statut `PUBLIE`, capacité 50, clubId 1)
2. **Atelier Spring Boot & Microservices** (statut `BROUILLON`, capacité 30, clubId 1)
3. **Conférence Cybersécurité & Cloud** (statut `PUBLIE`, capacité 100, clubId 2)

---

## 📂 Collection de Requêtes HTTP

Un fichier de tests d'API prêt à l'emploi compatible avec le client HTTP d'IntelliJ IDEA est disponible à la racine du module :
- `event-requests.http` : contient un cas nominal et un cas d'erreur pour chacun des endpoints de l'API REST.
