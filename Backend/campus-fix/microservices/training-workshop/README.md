# Microservice `training-workshop` (CampusFix)

Microservice Spring Boot de gestion des **formations**, **sessions**, **inscriptions** (avec liste d'attente et promotion automatique) et **présences**, intégré à **Eureka**, **Spring Boot Actuator**, **OpenAPI / Swagger**, **OpenFeign** (avec fallbacks et mode mock), **RabbitMQ** (non bloquant), **Keycloak JWT** (activable par configuration), **Docker** et exposé via l'**API Gateway**.

## Ordre de démarrage

1. **MySQL (XAMPP)** : démarrer le service MySQL sur `localhost:3306` (utilisateur `root`, mot de passe vide ; base `training_db` créée automatiquement).
2. **Eureka Server** (`Backend/campus-fix/microservices/eureka`, port `8761`) :
   ```bash
   cd Backend/campus-fix/microservices/eureka
   ./mvnw spring-boot:run
   ```
3. **Training Workshop — Instance 1** (port `8083`) :
   ```bash
   cd Backend/campus-fix/microservices/training-workshop
   ./mvnw spring-boot:run
   ```
4. **Training Workshop — Instance 2** (port `8093`, optionnel pour tester le Load Balancing Round Robin) :
   ```bash
   cd Backend/campus-fix/microservices/training-workshop
   ./mvnw spring-boot:run -Dspring-boot.run.arguments=--server.port=8093
   ```
   Ou depuis le JAR généré par `./mvnw clean install` :
   ```bash
   java -jar target/training-workshop-0.0.1-SNAPSHOT.jar --server.port=8093
   ```
5. **API Gateway** (`Backend/campus-fix/microservices/Gateway`, port `8089`) :
   ```bash
   cd Backend/campus-fix/microservices/Gateway
   ./mvnw spring-boot:run
   ```

## URLs utiles

- **Service direct (`training-workshop`)** :
  - API : `http://localhost:8083/api/formations`
  - Swagger UI : http://localhost:8083/swagger-ui.html
  - OpenAPI JSON : http://localhost:8083/v3/api-docs
  - Actuator Health : http://localhost:8083/actuator/health
  - Actuator Info : http://localhost:8083/actuator/info
  - Actuator Metrics : http://localhost:8083/actuator/metrics
  - Métriques requêtes HTTP : http://localhost:8083/actuator/metrics/http.server.requests
- **Eureka Dashboard** :
  - http://localhost:8761
- **API Gateway** :
  - Route préfixée : `http://localhost:8089/training/api/formations`
  - Route directe : `http://localhost:8089/api/formations`
  - Swagger unifié : http://localhost:8089/swagger-ui.html (sélectionner **Training-Workshop**)

## Importer la collection Postman

1. Ouvrir Postman → **Import**.
2. Sélectionner le fichier `postman/Training-Workshop-Gateway.postman_collection.json`.
3. Vérifier la variable de collection `gateway` = `http://localhost:8089`.
4. Exécuter les dossiers dans l'ordre (`1. Formations` → `2. Sessions` → `3. Inscriptions` → `4. Presences` → `5. Statistiques`) : chaque requête passe par `/training/api/...` sur la Gateway et contient un script de test vérifiant le code HTTP attendu.

## Captures d'écran à réaliser (Ateliers)

1. **Dashboard Eureka (`http://localhost:8761`)** montrant `TRAINING-WORKSHOP` avec **deux instances** (`8083` et `8093`).
2. **Actuator Health (`http://localhost:8083/actuator/health`)** affichant `status: UP`, `db: MySQL`, `integration` (`mockMode`, `service`).
3. **Actuator Info (`http://localhost:8083/actuator/info`)** affichant `app.name`, `version`, `description`, `team`.
4. **Actuator Metrics (`http://localhost:8083/actuator/metrics` et `/actuator/metrics/http.server.requests`)**.
5. **Passage à `DOWN` dans Eureka** après arrêt temporaire de MySQL dans XAMPP (via `eureka.client.healthcheck.enabled=true`).
6. **Swagger unifié de la Gateway (`http://localhost:8089/swagger-ui.html`)** avec l'API **Training-Workshop** sélectionnée et un endpoint exécuté.
7. **Résultats Postman** via la Gateway (`http://localhost:8089/training/api/...`) avec les tests verts.
8. **Logs DEBUG de la Gateway** montrant l'alternance (Round Robin) entre les instances `8083` et `8093` lors d'appels répétés à `GET /training/api/formations`.

## Fonctionnalités complémentaires intégrées

### CRUD complet des présences
- `POST /api/presences` : enregistrer une présence
- `GET /api/presences/{id}` : consulter une présence par identifiant
- `PUT /api/presences/{id}` : modifier une présence
- `DELETE /api/presences/{id}` : supprimer une présence
- `GET /api/sessions/{id}/presences` et `GET /api/inscriptions/{id}/presences`

### Communication asynchrone (RabbitMQ)
- Exchange topic : `campusfix.events`
- Routing keys publiées lors des opérations d'inscription : `training.inscription.created`, `training.inscription.promoted`, `training.inscription.cancelled`
- Désactivable via `training.rabbitmq.enabled=false` (`RABBITMQ_ENABLED=false`) ; en cas d'indisponibilité du broker, la publication est journalisée en avertissement sans bloquer l'API.

### Sécurité Keycloak (JWT Resource Server)
- Désactivée par défaut (`training.security.enabled=false` / `KEYCLOAK_ENABLED=false`) pour faciliter les tests locaux et via la Gateway.
- Pour l'activer avec Keycloak :
  ```bash
  KEYCLOAK_ENABLED=true SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_ISSUER_URI=http://localhost:8080/realms/campus-fix ./mvnw spring-boot:run
  ```
- Extrait automatiquement les rôles `realm_access.roles` du JWT Keycloak en autorités `ROLE_*`.

### Docker
Un `Dockerfile` multi-stage (Temurin 17, utilisateur non-root `spring`, port `8083`) est fourni à la racine du microservice :
```bash
docker build -t campusfix/training-workshop:1.0.0 .
docker run -p 8083:8083 -e DB_HOST=host.docker.internal -e EUREKA_SERVER=http://host.docker.internal:8761/eureka campusfix/training-workshop:1.0.0
```

### Tests automatisés
```bash
mvn test
```
