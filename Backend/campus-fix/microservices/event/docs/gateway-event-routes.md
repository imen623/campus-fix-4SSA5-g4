# Configuration des routes API Gateway pour le microservice Event

Ce document explique à l'équipe comment exposer le microservice **`event`** via la **Gateway** du projet Campus-Fix (`Backend/campus-fix/microservices/Gateway`), sans modifier le microservice `event` lui-même.

---

## 1. Informations vérifiées sur les modules actuels

- **Module Gateway (`microservices/Gateway`)** :
  - **Port actuel** : `8089` (`server.port=8089`) — *(aucun conflit avec `event` qui écoute sur `8085` ; attention si le TP utilise le port `9000`, dans notre projet la Gateway tourne sur `8089`)*.
  - **Spring Boot** : `4.2.0`
  - **Spring Cloud** : `2026.0.0` (Gateway `5.1.0`)
  - **Starter exact utilisé** : `org.springframework.cloud:spring-cloud-starter-gateway-server-webmvc` *(architecture **Gateway Server WebMVC**, basée sur Spring MVC / Servlet, et non WebFlux)*.
  - **Préfixe de configuration des routes** : `spring.cloud.gateway.server.webmvc.routes[i]...`
  - **Routes déjà déclarées** :
    - `routes[0]` : `INTERVENTION` (`lb://intervention`, `Path=/intervention/**`, `StripPrefix=1`)
    - `routes[1]` : `USER` (`lb://user`, `Path=/user/**`, `StripPrefix=1`)
  - **Route vers `event`** : aucune n'est encore déclarée.

- **Microservice Event (`microservices/event`)** :
  - `spring.application.name=event` (enregistré sous `EVENT` dans Eureka)
  - Port local : `8085`
  - Préfixe des endpoints REST : `/api/events/**`
  - Endpoints OpenAPI / Swagger : `/v3/api-docs` et `/swagger-ui.html`

---

## 2. Option A — Route statique (test sans Eureka)

À utiliser uniquement pour un test rapide en pointant directement sur `http://localhost:8085` dans `Gateway/src/main/resources/application.properties` :

```properties
# EVENT (route statique directe - pour test sans Eureka)
spring.cloud.gateway.server.webmvc.routes[2].id=EVENT
spring.cloud.gateway.server.webmvc.routes[2].uri=http://localhost:8085
spring.cloud.gateway.server.webmvc.routes[2].predicates[0]=Path=/api/events/**
```

> **Remarque :** On n'ajoute **pas** `StripPrefix=1` ici, car les contrôleurs d'`event` (`EvenementController` et `ParticipationController`) répondent directement sous `/api/events`.

---

## 3. Option B — Route dynamique via Eureka (recommandée)

Une fois `eureka` (`8761`) et `event` (`8085`) démarrés, la Gateway résout automatiquement l'instance via le LoadBalancer (`lb://event`) :

```properties
# EVENT (route dynamique via Eureka)
spring.cloud.gateway.server.webmvc.routes[2].id=EVENT
spring.cloud.gateway.server.webmvc.routes[2].uri=lb://event
spring.cloud.gateway.server.webmvc.routes[2].predicates[0]=Path=/api/events/**
```

Test via la Gateway (`8089`) :
- `GET http://localhost:8089/api/events` → redirigé vers `lb://event/api/events`
- `POST http://localhost:8089/api/events` → redirigé vers `lb://event/api/events`

---

## 4. Agrégation de la documentation Swagger (OpenAPI) dans la Gateway

Dans `Gateway/src/main/resources/application.properties`, le portail Swagger unifié attend des URLs préfixées par le nom du service (ex. `/user/v3/api-docs`).  
Comme l'endpoint OpenAPI du service Event est exposé à la racine **`/v3/api-docs`** (et non sous `/api/events`), il faut ajouter une route dédiée dans la Gateway qui transforme `/event/...` vers `/...`.

### Solution 1 : avec `RewritePath` (recommandée)

```properties
# EVENT OpenAPI / Swagger via RewritePath
spring.cloud.gateway.server.webmvc.routes[3].id=EVENT_DOCS
spring.cloud.gateway.server.webmvc.routes[3].uri=lb://event
spring.cloud.gateway.server.webmvc.routes[3].predicates[0]=Path=/event/v3/api-docs/**
spring.cloud.gateway.server.webmvc.routes[3].filters[0]=RewritePath=/event/(?<segment>.*), /\\${segment}
```

> **Attention au `\` devant `${segment}` dans `.properties` :** en fichier `.properties` Spring Boot, `${segment}` seul est interprété comme une variable d'environnement Spring. L'échappement `\\${segment}` (ou `/${segment}` en YAML) évite une erreur au démarrage.

### Solution 2 : alternative simple avec `StripPrefix=1` (cohérente avec `USER` et `INTERVENTION`)

```properties
# EVENT OpenAPI / Swagger via StripPrefix=1
spring.cloud.gateway.server.webmvc.routes[3].id=EVENT_DOCS
spring.cloud.gateway.server.webmvc.routes[3].uri=lb://event
spring.cloud.gateway.server.webmvc.routes[3].predicates[0]=Path=/event/v3/api-docs/**
spring.cloud.gateway.server.webmvc.routes[3].filters[0]=StripPrefix=1
```

Ainsi, une requête vers `http://localhost:8089/event/v3/api-docs` supprime le premier segment `/event` et appelle `lb://event/v3/api-docs`.

### Ajout au portail Swagger unifié de la Gateway

Dans `Gateway/src/main/resources/application.properties`, ajouter à la suite de `urls[0]` (User) :

```properties
springdoc.swagger-ui.urls[1].name=Event
springdoc.swagger-ui.urls[1].url=/event/v3/api-docs
```

L'API Event apparaîtra alors dans le menu déroulant de **http://localhost:8089/swagger-ui.html**.

---

## 5. Fichier concerné côté équipe (à modifier par le responsable Gateway)

- **`Backend/campus-fix/microservices/Gateway/src/main/resources/application.properties`** : ajout des blocs `routes[2]`, `routes[3]` et `springdoc.swagger-ui.urls[1]` ci-dessus.
