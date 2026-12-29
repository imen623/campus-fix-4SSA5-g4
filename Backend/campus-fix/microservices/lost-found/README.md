# Lost & Found Microservice — CampusFix

Microservice Spring Boot pour la gestion des **objets perdus et trouvés** sur le campus CampusFix.

---

## Fonctionnalités

- **Déclarations** : Déclarer un objet perdu (`PERDU`) ou signaler un objet trouvé (`TROUVE`)
- **Réclamations** : Réclamer la propriété d'un objet trouvé
- **Workflow automatique** : Quand une réclamation est acceptée, la déclaration devient `RESOLU` et les autres réclamations sont automatiquement rejetées
- **Filtres & Pagination** : Filtrer par type, catégorie, statut
- **Intégration inter-services** : clients Feign vers `user`, `room-resource` et `event` via Eureka, avec mode mock activable
- **Sécurité** : JWT Keycloak, rôles et règles de propriété
- **Événements** : publication RabbitMQ non bloquante vers `campusfix.events`

---

## Prérequis

- Java 17
- Maven (via le wrapper inclus `mvnw`)
- **XAMPP avec MySQL** démarré
- **Keycloak** (port `8180`, realm `campus-fix`) : tous les appels `/api/**` exigent un JWT
- *(optionnel)* **RabbitMQ** (port `5672`) : le service fonctionne sans lui

---

## Démarrage rapide

### Ordre de démarrage recommandé

1. **MySQL (XAMPP)** : Ouvrir le panneau de contrôle XAMPP et démarrer **MySQL** (port `3306`). La base `lostfound_db` est créée automatiquement au premier démarrage.
2. **Eureka Server** : Démarrer le serveur de découverte Eureka (`Backend/campus-fix/microservices/eureka`) sur le port `8761` (`http://localhost:8761/eureka`).
3. **Microservice `lost-found`** : Lancer ce microservice sur le port `8084`.
4. **Keycloak, `user`, `room-resource` et `event`** : nécessaires en mode réel. Pour une démonstration sans les trois services, voir le mode mock ci-dessous (Keycloak reste requis).
5. **API Gateway** : Démarrer `Backend/campus-fix/microservices/Gateway` sur le port `8089` *(nécessite Java 21 pour Eureka & Gateway)*.

```bash
# Depuis le répertoire lost-found/
./mvnw spring-boot:run
```

Ou sous Windows :

```cmd
mvnw.cmd spring-boot:run
```

L'application démarre sur le **port 8084** et s'enregistre auprès d'Eureka. Elle y apparaît `DOWN` pendant environ 30 secondes, puis `UP` : la Gateway ne la trouve qu'à ce moment-là.

### Lancer une seconde instance (multi-instance)

Pour démarrer une seconde instance en parallèle (par exemple sur le port `8095`) :

```bash
./mvnw spring-boot:run -Dspring-boot.run.arguments="--server.port=8095"
```

Ou depuis le JAR compilé :

```bash
java -jar target/lost-found-0.0.1-SNAPSHOT.jar --server.port=8095
```

### Actuator & Monitoring

- **Health** : `http://localhost:8084/actuator/health` *(public ; le détail `db`, `integration`… n'est visible qu'avec un JWT)*
- **Info** *(rôle ADMIN)* : `http://localhost:8084/actuator/info`
- **Metrics** *(rôle ADMIN)* : `http://localhost:8084/actuator/metrics`

### Accès via API Gateway (port 8089)

- **Route API directe** : `http://localhost:8089/api/lost-found/declarations` *(redirigé vers `/api/declarations`)*
- **Route Swagger / préfixe service** : `http://localhost:8089/lost-found/api/declarations`
- **Swagger UI unifié** : `http://localhost:8089/swagger-ui.html` *(sélectionner **Lost & Found** ; la Gateway exige actuellement un JWT, voir [docs/CHANGEMENTS_HORS_PERIMETRE.md](docs/CHANGEMENTS_HORS_PERIMETRE.md))*

### Accéder à Swagger UI (direct)

```
http://localhost:8084/swagger-ui.html
```

Cliquer sur **Authorize** et coller un JWT pour exécuter les requêtes.

Documentation OpenAPI JSON :

```
http://localhost:8084/v3/api-docs
```

---

## Configuration

| Propriété | Variable d'environnement | Valeur par défaut | Description |
|-----------|--------------------------|-------------------|-------------|
| `server.port` | `SERVER_PORT` | `8084` | Port du service |
| `spring.datasource.url` | `DB_HOST`, `DB_PORT`, `DB_NAME` | `localhost`, `3306`, `lostfound_db` | Base MySQL |
| `spring.datasource.username` / `password` | `DB_USER`, `DB_PASSWORD` | `root`, vide | Compte MySQL |
| `eureka.client.service-url.defaultZone` | `EUREKA_SERVER` | `http://localhost:8761/eureka` | Serveur Eureka |
| `...jwt.issuer-uri` | `KEYCLOAK_ISSUER_URI` | `http://localhost:8180/realms/campus-fix` | Realm Keycloak |
| `...jwt.audiences` | `KEYCLOAK_AUDIENCE` | `campusfix-api` | Audience exigée dans le JWT |
| `integration.mock-enabled` | `INTEGRATION_MOCK_ENABLED` | `false` | Si `true`, les appels Feign sont simulés |
| `integration.mock-user-id` | `INTEGRATION_MOCK_USER_ID` | `1` | Identifiant de l'utilisateur connecté en mode mock |
| `integration.user-service.url` | `USER_SERVICE_URL` | vide (Eureka : `user`) | Adresse directe : `http://localhost:8087` |
| `integration.room-service.url` | `ROOM_SERVICE_URL` | vide (Eureka : `room-resource`) | Adresse directe : `http://localhost:8086` |
| `integration.event-service.url` | `EVENT_SERVICE_URL` | vide (Eureka : `event`) | Adresse directe : `http://localhost:8085` |
| `lostfound.rabbitmq.enabled` | `RABBITMQ_ENABLED` | `true` | Publication des événements |
| `spring.rabbitmq.*` | `RABBITMQ_HOST`, `RABBITMQ_PORT`, `RABBITMQ_USER`, `RABBITMQ_PASSWORD` | `localhost`, `5672`, `guest`, `guest` | Broker RabbitMQ |

### Mode mock (démonstration sans user, room-resource et event)

```powershell
$env:INTEGRATION_MOCK_ENABLED = "true"
.\mvnw.cmd spring-boot:run
```

Un JWT Keycloak reste nécessaire. Dans ce mode, tout utilisateur connecté porte l'identifiant `1`.

### Docker

```bash
docker build -t campusfix/lost-found .
docker run -p 8084:8084 -e DB_HOST=host.docker.internal -e EUREKA_SERVER=http://host.docker.internal:8761/eureka -e RABBITMQ_HOST=host.docker.internal -e KEYCLOAK_ISSUER_URI=http://host.docker.internal:8180/realms/campus-fix campusfix/lost-found
```

`KEYCLOAK_ISSUER_URI` doit être identique à la valeur `iss` des jetons : ils doivent donc être émis avec cette même adresse.

---

## Sécurité

Swagger, `/v3/api-docs` et `/actuator/health` sont publics. Tout le reste exige un JWT ; les rôles viennent de `realm_access.roles`.
Le compte Keycloak doit être lié à un compte du service User (`keycloakId`), sauf pour les opérations faites par un gestionnaire ou un ADMIN.

| Opération | Autorisé |
|-----------|----------|
| Lire les déclarations et les statistiques | Tout utilisateur connecté |
| Créer une déclaration ou une réclamation | Tout utilisateur connecté, pour lui-même (`userId` facultatif) ; `ADMIN` pour un autre |
| Modifier, clôturer ou supprimer une déclaration | Son auteur, `GESTIONNAIRE_OBJETS_TROUVES`, `ADMIN` |
| Accepter ou rejeter une réclamation | `GESTIONNAIRE_OBJETS_TROUVES`, `ADMIN` |
| Lire une réclamation | Son auteur, l'auteur de la déclaration, `GESTIONNAIRE_OBJETS_TROUVES`, `ADMIN` |
| Lister les données d'un utilisateur | Lui-même, `GESTIONNAIRE_OBJETS_TROUVES`, `ADMIN` |

---

## Règles métier

- **Statuts** : `EN_ATTENTE` → `RESOLU`, `FERME` ou `ARCHIVE` ; `FERME` → `EN_ATTENTE` ou `ARCHIVE` ; `RESOLU` → `ARCHIVE`. Un objet restitué ne peut plus être rouvert.
- Passer à `RESOLU` ou `ARCHIVE` rejette les réclamations encore en attente.
- Une déclaration `RESOLU` ou `ARCHIVE` n'est plus modifiable. Son type est figé dès qu'elle a une réclamation.
- On ne réclame qu'un objet `TROUVE`, `EN_ATTENTE`, déclaré par quelqu'un d'autre, et une seule fois.

| Code | Cas |
|------|-----|
| `400` | Validation, JSON ou paramètre invalide, règle métier |
| `401` / `403` | JWT absent ou invalide / droits insuffisants ou compte non lié |
| `404` | Déclaration, réclamation, utilisateur, salle ou événement introuvable |
| `409` | Réclamation déjà existante |
| `503` | Service `user`, `room-resource` ou `event` indisponible lors d'une écriture |

En lecture, un service indisponible ne bloque pas la réponse : les noms concernés valent `null`.

---

## Événements RabbitMQ

Exchange topic durable `campusfix.events`, messages JSON, envoi après validation de la transaction.

| Clé de routage | `eventType` | Déclencheur |
|----------------|-------------|-------------|
| `lostfound.objet.retrouve` | `OBJET_RETROUVE` | Création d'une déclaration `TROUVE` |
| `lostfound.reclamation.created` | `RECLAMATION_CREATED` | Création d'une réclamation |
| `lostfound.objet.restitue` | `OBJET_RESTITUE` | Déclaration passée à `RESOLU` |

```json
{
  "eventType": "OBJET_RESTITUE",
  "declarationId": 12,
  "declarationTitre": "Sac bleu",
  "typeDeclaration": "TROUVE",
  "statutDeclaration": "RESOLU",
  "declarantId": 2,
  "reclamationId": 5,
  "reclamantId": 1,
  "occurredAt": "2026-12-26T22:24:01.18"
}
```

`reclamationId` et `reclamantId` valent `null` si aucune réclamation n'est concernée. Si RabbitMQ est absent, l'opération réussit et l'événement est perdu (avertissement dans les logs).

---

## Collection Postman

[postman/Lost-Found.postman_collection.json](postman/Lost-Found.postman_collection.json) : renseigner `tokenEtudiant`, `tokenGestionnaire` et `tokenAdmin`, puis exécuter les dossiers dans l'ordre.

---

## Endpoints principaux

### Déclarations

| Méthode | URL | Description |
|---------|-----|-------------|
| `POST` | `/api/declarations` | Créer une déclaration (perdu ou trouvé) |
| `GET` | `/api/declarations` | Lister (filtres: `type`, `categorie`, `statut` + pagination) |
| `GET` | `/api/declarations/{id}` | Obtenir une déclaration |
| `PUT` | `/api/declarations/{id}` | Modifier une déclaration |
| `DELETE` | `/api/declarations/{id}` | Supprimer une déclaration |
| `PATCH` | `/api/declarations/{id}/statut` | Changer le statut |
| `GET` | `/api/declarations/{id}/stats` | Statistiques des réclamations |

### Réclamations

| Méthode | URL | Description |
|---------|-----|-------------|
| `POST` | `/api/reclamations` | Créer une réclamation |
| `GET` | `/api/reclamations/{id}` | Obtenir une réclamation |
| `PATCH` | `/api/reclamations/{id}/statut` | Accepter ou rejeter une réclamation |
| `GET` | `/api/declarations/{id}/reclamations` | Réclamations d'une déclaration |

### Par utilisateur

| Méthode | URL | Description |
|---------|-----|-------------|
| `GET` | `/api/users/{userId}/declarations` | Déclarations d'un utilisateur |
| `GET` | `/api/users/{userId}/reclamations` | Réclamations d'un utilisateur |

---

## Entités & Enums

- **Declaration** : `id`, `titre`, `description`, `categorie`, `typeDeclaration`, `statut`, `userId`, `salleId` *(optionnel, room-resource MS)*, `eventId` *(optionnel, event MS)*, `lieu`, `dateEvenement`, `imageUrl`, `createdAt`, `updatedAt`
- **Reclamation** : `id`, `declaration`, `userId`, `message`, `statut`, `dateReclamation`, `updatedAt` *(contrainte unique `(declaration_id, userId)`)*

### Enums

- **TypeDeclaration** : `PERDU`, `TROUVE`
- **StatutDeclaration** : `EN_ATTENTE`, `RESOLU`, `FERME`, `ARCHIVE`
- **CategorieObjet** : `ELECTRONIQUE`, `DOCUMENT`, `VETEMENT`, `CLE`, `SAC`, `BIJOU`, `LIVRE`, `AUTRE`
- **StatutReclamation** : `EN_ATTENTE`, `ACCEPTEE`, `REJETEE`

---

## Lancer les tests

```bash
./mvnw test
```

Ou sous Windows :

```cmd
mvnw.cmd test
```

---

## Build complet

```bash
./mvnw clean install
```
