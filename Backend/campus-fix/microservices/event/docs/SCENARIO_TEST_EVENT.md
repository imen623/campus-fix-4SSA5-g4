# Scénario de Test & Validation — Microservice Event (`Campus-Fix`)

---

## 1. Tableau d'informations

| Champ | Valeur |
|---|---|
| **Projet** | Campus-Fix (`4SSA5 - Groupe 4`) |
| **Microservice** | `event` (`Event Service`) |
| **Port du service** | `8085` |
| **Branche Git** | `event` *(intégrée sur `main`)* |
| **Point d'entrée API Gateway** | `http://localhost:8089` *(préfixe `/event/**`)* |
| **Serveur Eureka** | `http://localhost:8761` |
| **Keycloak** | `http://localhost:8180` *(realm `campus-fix`)* |
| **Base de données** | MySQL `event_db` (`localhost:3306`, user `root`, mot de passe vide) |
| **Profil Spring actif par défaut** | `dev` (3 événements préchargés par `DevDataLoader` si la base est vide) |

---

## 2. Architecture et routage

```text
+-----------------------+
| Client                |  (Postman / PowerShell / Navigateur / Angular)
+-----------+-----------+
            |  HTTP : http://localhost:8089/event/api/events
            v
+-----------------------+
| API Gateway           |  Port 8089 (spring-cloud-starter-gateway-server-webmvc)
| (microservices/Gateway)|  Route id=EVENT : path("/event/**") -> stripPrefix(1)
+-----------+-----------+
            |  1. Retire "/event" -> "/api/events"
            |  2. Résout lb("event") via Eureka
            v
+-----------------------+
| Eureka Server         |  Port 8761 (microservices/eureka)
| Annuaire des services |  Contient : EVENT (IP:8085) et GATEWAY (IP:8089)
+-----------+-----------+
            |  Retourne l'adresse de l'instance "event"
            v
+-----------------------+
| Microservice Event    |  spring.application.name=event | Port 8085
| (microservices/event) |  Contrôleurs sous /api/events/** | Swagger /v3/api-docs
+-----------+-----------+
            |  (Optionnel si salleId fourni : Feign lb://room-resource)
            |  Spring Data JPA / Hibernate (ddl-auto=update)
            v
+-----------------------+
| MySQL : event_db      |  Port 3306
|                       |  Tables : evenements, participations
+-----------------------+
```

- **Route déclarée dans `GatewayApplication.java`** :
  - `route("EVENT").route(path("/event/**"), http()).before(stripPrefix(1)).filter(lb("event"))`
- **Entrée Swagger dans `Gateway/src/main/resources/application.properties`** :
  - `springdoc.swagger-ui.urls[3].name=Event`
  - `springdoc.swagger-ui.urls[3].url=/event/v3/api-docs`

---

## 3. Ordre et commandes de démarrage (PowerShell)

**Ordre obligatoire :** `1. MySQL (3306)` et `Keycloak (8180)` → `2. Eureka (8761)` → `3. Event (8085)` → `4. Gateway (8089)`

> **Keycloak :** la Gateway refuse toute requête sans jeton (`401`). Keycloak doit donc être démarré avec le realm `campus-fix` avant les tests.

1. **MySQL** : démarrer MySQL sur le port `3306` (ex. via le panneau XAMPP → *Start MySQL*). La base `event_db` est créée automatiquement (`createDatabaseIfNotExist=true`).

2. **Terminal 1 — Eureka (`8761`)** *(attendre qu'il affiche `Started EurekaApplication`)* :
   ```powershell
   $env:JAVA_HOME="C:\Users\RIHEM\.jdks\jbr-17.0.14"
   cd C:\Users\RIHEM\campus-fix-4SSA5-g4\Backend\campus-fix\microservices\eureka
   .\mvnw.cmd spring-boot:run "-Djava.version=17"
   ```

3. **Terminal 2 — Event Service (`8085`)** :
   ```powershell
   $env:JAVA_HOME="C:\Users\RIHEM\.jdks\jbr-17.0.14"
   cd C:\Users\RIHEM\campus-fix-4SSA5-g4\Backend\campus-fix\microservices\event
   .\mvnw.cmd spring-boot:run
   ```

4. **Terminal 3 — API Gateway (`8089`)** :
   ```powershell
   $env:JAVA_HOME="C:\Users\RIHEM\.jdks\jbr-17.0.14"
   cd C:\Users\RIHEM\campus-fix-4SSA5-g4\Backend\campus-fix\microservices\Gateway
   .\mvnw.cmd spring-boot:run "-Djava.version=17"
   ```

> **Délai d'enregistrement (~30 secondes) :** après le démarrage d'`event` et de `Gateway`, attendre environ **30 secondes** pour que les heartbeats Eureka et le cache du LoadBalancer de la Gateway soient synchronisés avant de tester les routes `lb://event`.

### Obtenir le jeton (à faire avant tous les tests)

Dans le terminal qui servira aux tests, saisir le secret du client Keycloak `campusfix-postman` (il n'est écrit dans aucun fichier) :
```powershell
$env:KEYCLOAK_CLIENT_SECRET = Read-Host "Secret du client"
```
Demander le jeton :
```powershell
$token = (Invoke-RestMethod -Method Post -Uri "http://localhost:8180/realms/campus-fix/protocol/openid-connect/token" -Body @{ grant_type = "client_credentials"; client_id = "campusfix-postman"; client_secret = $env:KEYCLOAK_CLIENT_SECRET }).access_token
```
Préparer l'en-tête utilisé par toutes les commandes du scénario :
```powershell
$headers = @{ Authorization = "Bearer $token" }
```

Le compte de service doit avoir le rôle `ADMIN`, qui permet toutes les étapes. Si un test répond soudain `401`, le jeton a expiré : relancer les deux dernières commandes. Détails dans [`SECURITY_EVENT.md`](SECURITY_EVENT.md).

---

## 4. Tests d'infrastructure (T1, T2, T3, T4)

### T1 — Enregistrement dans Eureka
- Ouvrir **http://localhost:8761/** dans le navigateur (ou vérifier en PowerShell) :
  ```powershell
  Invoke-RestMethod -Uri "http://localhost:8761/eureka/apps" -Headers @{Accept="application/json"} | ConvertTo-Json -Depth 3
  ```
- **Résultat attendu :** dans *Instances currently registered with Eureka*, les applications **`EVENT`** (`port 8085`) et **`GATEWAY`** (`port 8089`) apparaissent avec le statut **`UP`**.

### T2 — Documentation Swagger d'Event
- Ouvrir **http://localhost:8085/swagger-ui.html** dans le navigateur (accès direct, public).
- Vérifier que la documentation passe aussi par la Gateway, avec le jeton :
  ```powershell
  (Invoke-WebRequest -Uri "http://localhost:8089/event/v3/api-docs" -Headers $headers -UseBasicParsing).StatusCode
  ```
- **Résultat attendu :** Swagger affiche les endpoints `/api/events/**` avec le bouton **Authorize**, et la commande affiche `200`.
- **Remarque :** le portail `http://localhost:8089/swagger-ui.html` répond `401` dans le navigateur, car la Gateway demande un jeton pour toutes ses pages.

### T3 — Routage Gateway vers Event
- Tester le passage complet `Client -> Gateway (8089) -> Eureka -> Event (8085)` :
  ```powershell
  (Invoke-WebRequest -Uri "http://localhost:8089/event/api/events" -Headers $headers -UseBasicParsing).StatusCode
  ```
- **Résultat attendu :** HTTP **`200 OK`** avec la liste JSON des événements de `event_db` (3 événements insérés par `DevDataLoader` si la base était vide).

### T4 — Contrôle de la sécurité
- Lecture publique, en direct sur Event et sans jeton :
  ```powershell
  (Invoke-WebRequest -Uri "http://localhost:8085/api/events" -UseBasicParsing).StatusCode
  ```
- Écriture en direct sur Event, sans jeton :
  ```powershell
  try { Invoke-WebRequest -Uri "http://localhost:8085/api/events/1/publish" -Method Patch -UseBasicParsing } catch { $_.Exception.Response.StatusCode.value__ }
  ```
- Requête via la Gateway, sans jeton :
  ```powershell
  try { Invoke-WebRequest -Uri "http://localhost:8089/event/api/events" -UseBasicParsing } catch { $_.Exception.Response.StatusCode.value__ }
  ```
- **Résultat attendu :** `200`, puis `401`, puis `401`.

---

## 5. Scénario fil rouge — "Hackathon Campus" (via Gateway `http://localhost:8089/event/...`)

> **Astuce PowerShell pour les codes d'erreur (400 / 404 / 409) :** sous Windows PowerShell 5.1, `Invoke-WebRequest` lève une exception sur les statuts `4xx`. Les blocs ci-dessous utilisent un petit `try / catch` sur les cas d'erreur pour afficher proprement le code HTTP et le corps JSON retourné.
>
> **Événements sans `salleId` :** les étapes de démonstration ci-dessous omettent `salleId` (`null`) afin que le scénario fonctionne même si le microservice `room-resource` n'est pas démarré. Un test optionnel de réservation de salle est décrit à la fin de cette section.

---

### Étape 1 — Lister tous les événements puis filtrer
- **Méthode & URL :**
  - Liste complète : `GET http://localhost:8089/event/api/events`
  - Filtre par statut : `GET http://localhost:8089/event/api/events?statut=PUBLIE`
- **Corps JSON :** *(aucun)*
- **Commande PowerShell :**
  ```powershell
  Invoke-RestMethod -Uri "http://localhost:8089/event/api/events" -Headers $headers
  Invoke-RestMethod -Uri "http://localhost:8089/event/api/events?statut=PUBLIE" -Headers $headers
  ```
- **Résultat attendu :**
  - **Code HTTP :** `200 OK`
  - **Réponse :** tableau JSON d'`EvenementResponse`. Le second appel ne retourne que les événements ayant le statut `"PUBLIE"`.

---

### Étape 2 — Créer l'événement `"Demo Hackathon Campus"` (capacité max = `1`, sans `salleId`)
*(On fixe `capaciteMax: 1` afin de pouvoir démontrer facilement le cas "capacité atteinte" aux étapes 7 à 9.)*
- **Méthode & URL :** `POST http://localhost:8089/event/api/events`
- **Corps JSON :**
  ```json
  {
    "titre": "Demo Hackathon Campus",
    "description": "Hackathon de démonstration pour la validation",
    "dateDebut": "2026-12-20T09:00:00",
    "dateFin": "2026-12-21T18:00:00",
    "organisateurId": 10,
    "capaciteMax": 1
  }
  ```
- **Commande PowerShell :**
  ```powershell
  $body = '{"titre":"Demo Hackathon Campus","description":"Hackathon de démonstration pour la validation","dateDebut":"2026-12-20T09:00:00","dateFin":"2026-12-21T18:00:00","organisateurId":10,"capaciteMax":1}'
  $resp = Invoke-WebRequest -Uri "http://localhost:8089/event/api/events" -Headers $headers -Method Post -ContentType "application/json; charset=utf-8" -Body ([System.Text.Encoding]::UTF8.GetBytes($body)) -UseBasicParsing
  Write-Output "Status: $($resp.StatusCode)"
  Write-Output "Location: $($resp.Headers['Location'])"
  $created = $resp.Content | ConvertFrom-Json
  $eventId = $created.id
  $resp.Content
  ```
- **Résultat attendu :**
  - **Code HTTP :** `201 Created`
  - **En-tête :** `Location` contenant `/api/events/<id>`
  - **Corps :** l'objet `EvenementResponse` avec `"statut": "BROUILLON"` imposé automatiquement à la création et `"salleId": null`.

---

### Étape 3 — Consulter l'événement par ID (`200`), puis un ID inexistant (`404`)
- **Méthode & URL :**
  - Existant : `GET http://localhost:8089/event/api/events/{id}`
  - Inexistant : `GET http://localhost:8089/event/api/events/999999`
- **Corps JSON :** *(aucun)*
- **Commande PowerShell :**
  ```powershell
  Invoke-RestMethod -Uri "http://localhost:8089/event/api/events/$eventId" -Headers $headers

  try {
    Invoke-WebRequest -Uri "http://localhost:8089/event/api/events/999999" -Headers $headers -UseBasicParsing
  } catch {
    $sr = New-Object System.IO.StreamReader($_.Exception.Response.GetResponseStream())
    Write-Output "Status: $($_.Exception.Response.StatusCode.value__)"
    $sr.ReadToEnd()
  }
  ```
- **Résultat attendu :**
  - Sur `$eventId` : **`200 OK`** avec les détails de `"Demo Hackathon Campus"`.
  - Sur `999999` : **`404 Not Found`** avec JSON uniforme `ErrorResponse` :
    - `status`: `404`, `error`: `"Not Found"`, `message`: `"Événement introuvable avec l'identifiant 999999"`, `path`: `"/api/events/999999"`.

---

### Étape 4 — Modifier l'événement (`200`), puis tester la validation (`400`)

#### 4a. Modification valide (`200 OK`)
- **Méthode & URL :** `PUT http://localhost:8089/event/api/events/{id}`
- **Corps JSON :**
  ```json
  {
    "titre": "Demo Hackathon Campus (Mis à jour)",
    "description": "Description mise à jour pour la soutenance",
    "dateDebut": "2026-12-20T10:00:00",
    "dateFin": "2026-12-21T19:00:00",
    "organisateurId": 10,
    "capaciteMax": 1
  }
  ```
- **Commande PowerShell :**
  ```powershell
  $body = '{"titre":"Demo Hackathon Campus (Mis à jour)","description":"Description mise à jour pour la soutenance","dateDebut":"2026-12-20T10:00:00","dateFin":"2026-12-21T19:00:00","organisateurId":10,"capaciteMax":1}'
  $resp = Invoke-WebRequest -Uri "http://localhost:8089/event/api/events/$eventId" -Headers $headers -Method Put -ContentType "application/json; charset=utf-8" -Body ([System.Text.Encoding]::UTF8.GetBytes($body)) -UseBasicParsing
  Write-Output "Status: $($resp.StatusCode)"
  $resp.Content
  ```
- **Résultat attendu :** **`200 OK`**, `titre` et `description` mis à jour, `statut` toujours `"BROUILLON"`.

#### 4b. Modification invalide (`400 Bad Request` — titre vide, dateFin antérieure à dateDebut, capaciteMax = 0)
- **Méthode & URL :** `PUT http://localhost:8089/event/api/events/{id}`
- **Corps JSON :**
  ```json
  {
    "titre": "",
    "description": "Données invalides",
    "dateDebut": "2026-12-22T10:00:00",
    "dateFin": "2026-12-20T09:00:00",
    "organisateurId": 10,
    "capaciteMax": 0
  }
  ```
- **Commande PowerShell :**
  ```powershell
  $bodyInvalid = '{"titre":"","description":"Données invalides","dateDebut":"2026-12-22T10:00:00","dateFin":"2026-12-20T09:00:00","organisateurId":10,"capaciteMax":0}'
  try {
    Invoke-WebRequest -Uri "http://localhost:8089/event/api/events/$eventId" -Headers $headers -Method Put -ContentType "application/json; charset=utf-8" -Body ([System.Text.Encoding]::UTF8.GetBytes($bodyInvalid)) -UseBasicParsing
  } catch {
    $sr = New-Object System.IO.StreamReader($_.Exception.Response.GetResponseStream())
    Write-Output "Status: $($_.Exception.Response.StatusCode.value__)"
    $sr.ReadToEnd()
  }
  ```
- **Résultat attendu :** **`400 Bad Request`** avec :
  - `message`: `"Échec de validation des données fournies"`
  - `errors`: map listant `titre`, `dateFinAfterDateDebut` et `capaciteMax`.

---

### Étape 5 — Tenter de s'inscrire à un événement encore en `BROUILLON` (`409`)
- **Méthode & URL :** `POST http://localhost:8089/event/api/events/{id}/registrations`
- **Corps JSON :**
  ```json
  {
    "utilisateurId": 101
  }
  ```
- **Commande PowerShell :**
  ```powershell
  $regBody = '{"utilisateurId":101}'
  try {
    Invoke-WebRequest -Uri "http://localhost:8089/event/api/events/$eventId/registrations" -Headers $headers -Method Post -ContentType "application/json; charset=utf-8" -Body ([System.Text.Encoding]::UTF8.GetBytes($regBody)) -UseBasicParsing
  } catch {
    $sr = New-Object System.IO.StreamReader($_.Exception.Response.GetResponseStream())
    Write-Output "Status: $($_.Exception.Response.StatusCode.value__)"
    $sr.ReadToEnd()
  }
  ```
- **Résultat attendu :** **`409 Conflict`** :
  - `message`: `"Impossible de s'inscrire : l'événement n'est pas au statut PUBLIE (statut actuel : BROUILLON)"`

---

### Étape 6 — Publier l'événement (`200`)
- **Méthode & URL :** `PATCH http://localhost:8089/event/api/events/{id}/publish`
- **Corps JSON :** *(aucun)*
- **Commande PowerShell :**
  ```powershell
  $resp = Invoke-WebRequest -Uri "http://localhost:8089/event/api/events/$eventId/publish" -Headers $headers -Method Patch -UseBasicParsing
  Write-Output "Status: $($resp.StatusCode)"
  $resp.Content
  ```
- **Résultat attendu :** **`200 OK`** avec `"statut": "PUBLIE"`.

---

### Étape 7 — Inscrire un participant (`201 Created`)
- **Méthode & URL :** `POST http://localhost:8089/event/api/events/{id}/registrations`
- **Corps JSON :**
  ```json
  {
    "utilisateurId": 101
  }
  ```
- **Commande PowerShell :**
  ```powershell
  $regBody = '{"utilisateurId":101}'
  $resp = Invoke-WebRequest -Uri "http://localhost:8089/event/api/events/$eventId/registrations" -Headers $headers -Method Post -ContentType "application/json; charset=utf-8" -Body ([System.Text.Encoding]::UTF8.GetBytes($regBody)) -UseBasicParsing
  Write-Output "Status: $($resp.StatusCode)"
  Write-Output "Location: $($resp.Headers['Location'])"
  $resp.Content
  ```
- **Résultat attendu :** **`201 Created`**, header `Location` contenant `/api/events/<id>/registrations/101`, corps `ParticipationResponse` avec `"statut": "INSCRIT"` *(et publication asynchrone dans RabbitMQ si actif, sinon erreur journalisée sans bloquer)*.

---

### Étape 8 — Tester la double inscription du même utilisateur (`409`)
- **Méthode & URL :** `POST http://localhost:8089/event/api/events/{id}/registrations`
- **Corps JSON :**
  ```json
  {
    "utilisateurId": 101
  }
  ```
- **Commande PowerShell :**
  ```powershell
  $regBody = '{"utilisateurId":101}'
  try {
    Invoke-WebRequest -Uri "http://localhost:8089/event/api/events/$eventId/registrations" -Headers $headers -Method Post -ContentType "application/json; charset=utf-8" -Body ([System.Text.Encoding]::UTF8.GetBytes($regBody)) -UseBasicParsing
  } catch {
    $sr = New-Object System.IO.StreamReader($_.Exception.Response.GetResponseStream())
    Write-Output "Status: $($_.Exception.Response.StatusCode.value__)"
    $sr.ReadToEnd()
  }
  ```
- **Résultat attendu :** **`409 Conflict`** :
  - `message`: `"L'utilisateur 101 est déjà inscrit à cet événement."`

---

### Étape 9 — Tester la capacité maximale atteinte (`409`)
*(L'événement a `capaciteMax: 1` et l'utilisateur `101` occupe déjà la seule place disponible.)*
- **Méthode & URL :** `POST http://localhost:8089/event/api/events/{id}/registrations`
- **Corps JSON :**
  ```json
  {
    "utilisateurId": 102
  }
  ```
- **Commande PowerShell :**
  ```powershell
  $regBody2 = '{"utilisateurId":102}'
  try {
    Invoke-WebRequest -Uri "http://localhost:8089/event/api/events/$eventId/registrations" -Headers $headers -Method Post -ContentType "application/json; charset=utf-8" -Body ([System.Text.Encoding]::UTF8.GetBytes($regBody2)) -UseBasicParsing
  } catch {
    $sr = New-Object System.IO.StreamReader($_.Exception.Response.GetResponseStream())
    Write-Output "Status: $($_.Exception.Response.StatusCode.value__)"
    $sr.ReadToEnd()
  }
  ```
- **Résultat attendu :** **`409 Conflict`** :
  - `message`: `"La capacité maximale de l'événement (1 places) est atteinte."`

---

### Étape 10 — Consulter les participants et les participations d'un utilisateur
- **Méthode & URL :**
  - Participants d'un événement : `GET http://localhost:8089/event/api/events/{id}/registrations`
  - Participations d'un utilisateur : `GET http://localhost:8089/event/api/events/users/101/registrations`
- **Corps JSON :** *(aucun)*
- **Commande PowerShell :**
  ```powershell
  Invoke-RestMethod -Uri "http://localhost:8089/event/api/events/$eventId/registrations" -Headers $headers
  Invoke-RestMethod -Uri "http://localhost:8089/event/api/events/users/101/registrations" -Headers $headers
  ```
- **Résultat attendu :** **`200 OK`** avec la liste des participations correspondantes.

---

### Étape 11 — Désinscrire le participant (`204 No Content`)
- **Méthode & URL :** `DELETE http://localhost:8089/event/api/events/{id}/registrations/101`
- **Corps JSON :** *(aucun)*
- **Commande PowerShell :**
  ```powershell
  $resp = Invoke-WebRequest -Uri "http://localhost:8089/event/api/events/$eventId/registrations/101" -Headers $headers -Method Delete -UseBasicParsing
  Write-Output "Status: $($resp.StatusCode)"
  ```
- **Résultat attendu :** **`204 No Content`** (la participation en base passe au statut `ANNULE`, ce qui libère la place).

---

### Étape 12 — Annuler l'événement (`200 OK`)
- **Méthode & URL :** `PATCH http://localhost:8089/event/api/events/{id}/cancel`
- **Corps JSON :** *(aucun)*
- **Commande PowerShell :**
  ```powershell
  $resp = Invoke-WebRequest -Uri "http://localhost:8089/event/api/events/$eventId/cancel" -Headers $headers -Method Patch -UseBasicParsing
  Write-Output "Status: $($resp.StatusCode)"
  $resp.Content
  ```
- **Résultat attendu :** **`200 OK`** avec `"statut": "ANNULE"`.

---

### Étape 13 — Tenter de modifier un événement `ANNULE` (`409 Conflict`)
- **Méthode & URL :** `PUT http://localhost:8089/event/api/events/{id}`
- **Corps JSON :**
  ```json
  {
    "titre": "Demo Modification Interdite",
    "description": "Ne doit pas passer car l'événement est annulé",
    "dateDebut": "2026-12-20T10:00:00",
    "dateFin": "2026-12-21T19:00:00",
    "organisateurId": 10,
    "capaciteMax": 10
  }
  ```
- **Commande PowerShell :**
  ```powershell
  $body = '{"titre":"Demo Modification Interdite","description":"Ne doit pas passer car l''événement est annulé","dateDebut":"2026-12-20T10:00:00","dateFin":"2026-12-21T19:00:00","organisateurId":10,"capaciteMax":10}'
  try {
    Invoke-WebRequest -Uri "http://localhost:8089/event/api/events/$eventId" -Headers $headers -Method Put -ContentType "application/json; charset=utf-8" -Body ([System.Text.Encoding]::UTF8.GetBytes($body)) -UseBasicParsing
  } catch {
    $sr = New-Object System.IO.StreamReader($_.Exception.Response.GetResponseStream())
    Write-Output "Status: $($_.Exception.Response.StatusCode.value__)"
    $sr.ReadToEnd()
  }
  ```
- **Résultat attendu :** **`409 Conflict`** :
  - `message`: `"Impossible de modifier un événement avec le statut ANNULE"`

---

### Étape 14 — Supprimer l'événement de démo (`204`), puis vérifier qu'il n'existe plus (`404`)
*(Ne supprime que l'événement `"Demo Hackathon Campus"` créé pendant la démo, sans toucher aux événements existants.)*
- **Méthode & URL :**
  - Suppression : `DELETE http://localhost:8089/event/api/events/{id}`
  - Vérification : `GET http://localhost:8089/event/api/events/{id}`
- **Corps JSON :** *(aucun)*
- **Commande PowerShell :**
  ```powershell
  $resp = Invoke-WebRequest -Uri "http://localhost:8089/event/api/events/$eventId" -Headers $headers -Method Delete -UseBasicParsing
  Write-Output "Delete Status: $($resp.StatusCode)"

  try {
    Invoke-WebRequest -Uri "http://localhost:8089/event/api/events/$eventId" -Headers $headers -UseBasicParsing
  } catch {
    $sr = New-Object System.IO.StreamReader($_.Exception.Response.GetResponseStream())
    Write-Output "Get after delete Status: $($_.Exception.Response.StatusCode.value__)"
    $sr.ReadToEnd()
  }
  ```
- **Résultat attendu :**
  - `DELETE` → **`204 No Content`**
  - `GET` juste après → **`404 Not Found`** (`"Événement introuvable avec l'identifiant <id>"`).

---

### Étape optionnelle — Réservation de salle avec `salleId` (intégration `Room & Resource`)
Lorsqu'un événement est créé avec un `salleId` non nul (`room.validation.enabled=true` par défaut), `EvenementService` appelle `RoomResourceServiceValidator.reserverSalle(...)` via OpenFeign vers `room-resource` (`GET /api/reservations/disponibilite` puis `POST /api/reservations`) :

- **Méthode & URL :** `POST http://localhost:8089/event/api/events`
- **Corps JSON :**
  ```json
  {
    "titre": "Demo Avec Salle",
    "description": "Vérifie la réservation synchrone de la salle 1",
    "dateDebut": "2026-12-28T09:00:00",
    "dateFin": "2026-12-28T12:00:00",
    "salleId": 1,
    "organisateurId": 10,
    "capaciteMax": 30
  }
  ```
- **Commande PowerShell :**
  ```powershell
  $bodyRoom = '{"titre":"Demo Avec Salle","description":"Vérifie la réservation synchrone de la salle 1","dateDebut":"2026-12-28T09:00:00","dateFin":"2026-12-28T12:00:00","salleId":1,"organisateurId":10,"capaciteMax":30}'
  try {
    $resp = Invoke-WebRequest -Uri "http://localhost:8089/event/api/events" -Headers $headers -Method Post -ContentType "application/json; charset=utf-8" -Body ([System.Text.Encoding]::UTF8.GetBytes($bodyRoom)) -UseBasicParsing
    Write-Output "Status: $($resp.StatusCode)"
    $resp.Content
  } catch {
    $sr = New-Object System.IO.StreamReader($_.Exception.Response.GetResponseStream())
    Write-Output "Status: $($_.Exception.Response.StatusCode.value__)"
    $sr.ReadToEnd()
  }
  ```
- **Cas possibles :**
  - **`201 Created`** : `room-resource` est démarré et la salle `1` est disponible → l'événement et la réservation sont créés.
  - **`409 Conflict`** : la salle est déjà occupée sur ce créneau (`"La salle 1 n'est pas disponible du ... au ..."` ou `"Réservation refusée par Room & Resource : ..."`) → la création de l'événement est annulée (rollback).
  - **`400 Bad Request`** : la salle n'existe pas dans `room-resource` (`"Salle introuvable : ..."`).
  - **`503 Service Unavailable`** : `room-resource` est arrêté ou injoignable (`"Le service Room & Resource est actuellement indisponible..."`).

**Suite — modifier puis supprimer cet événement** (`room-resource` démarré, après un `201` ci-dessus) :

Garder l'identifiant de l'événement et voir sa réservation :
```powershell
$roomEventId = ($resp.Content | ConvertFrom-Json).id
(Invoke-RestMethod -Uri "http://localhost:8086/api/reservations?eventId=$roomEventId") | Select-Object id, statut, dateDebut, dateFin
```
Changer les dates :
```powershell
$bodyRoom2 = '{"titre":"Demo Avec Salle","dateDebut":"2026-12-29T09:00:00","dateFin":"2026-12-29T12:00:00","salleId":1,"organisateurId":10,"capaciteMax":30}'
Invoke-RestMethod -Uri "http://localhost:8089/event/api/events/$roomEventId" -Headers $headers -Method Put -ContentType "application/json" -Body $bodyRoom2
(Invoke-RestMethod -Uri "http://localhost:8086/api/reservations?eventId=$roomEventId") | Select-Object id, statut, dateDebut, dateFin
```
Supprimer l'événement :
```powershell
Invoke-RestMethod -Uri "http://localhost:8089/event/api/events/$roomEventId" -Headers $headers -Method Delete
(Invoke-RestMethod -Uri "http://localhost:8086/api/reservations?eventId=$roomEventId") | Select-Object id, statut, dateDebut, dateFin
```
- **Résultat attendu :** après la modification, l'ancienne réservation est `ANNULEE` et une nouvelle existe au 29 décembre ; après la suppression, toutes sont `ANNULEE`.

---

## 6. Grille de validation finale

- [ ] **T1** : Eureka (`http://localhost:8761/`) affiche `EVENT` (port `8085`) et `GATEWAY` (port `8089`) en `UP`
- [ ] **T2** : Swagger d'Event (`http://localhost:8085/swagger-ui.html`) s'affiche et `/event/v3/api-docs` répond `200` via la Gateway avec un jeton
- [ ] **T3** : `GET http://localhost:8089/event/api/events` avec un jeton retourne `200 OK`
- [ ] **T4** : sans jeton, une écriture sur Event et toute requête via la Gateway retournent `401 Unauthorized`
- [ ] **Filtres** : `GET http://localhost:8089/event/api/events?statut=PUBLIE` retourne `200 OK`
- [ ] **Création** : `POST /event/api/events` (sans `salleId`) retourne `201 Created`, header `Location` et `statut: BROUILLON`
- [ ] **Lecture par ID** : `200 OK` sur ID valide et `404 Not Found` sur ID `999999`
- [ ] **Modification** : `PUT` retourne `200 OK` si valide, `400 Bad Request` avec map `errors` si données invalides
- [ ] **Règle non publié** : inscription avant publication retourne `409 Conflict`
- [ ] **Publication** : `PATCH /publish` passe le statut à `PUBLIE` (`200 OK`)
- [ ] **Inscription nominale** : `POST /registrations` retourne `201 Created` (`INSCRIT`)
- [ ] **Anti-doublon** : 2e inscription du même utilisateur retourne `409 Conflict`
- [ ] **Capacité max** : inscription quand `INSCRIT >= capaciteMax` retourne `409 Conflict`
- [ ] **Consultation inscriptions** : `GET /events/{id}/registrations` et `GET /users/{id}/registrations` retournent `200 OK`
- [ ] **Désinscription** : `DELETE /registrations/{utilisateurId}` retourne `204 No Content`
- [ ] **Annulation & verrouillage** : `PATCH /cancel` retourne `200 OK` (`ANNULE`), puis `PUT` sur cet événement retourne `409 Conflict`
- [ ] **Suppression** : `DELETE /event/api/events/{id}` retourne `204 No Content`, puis `GET` retourne `404 Not Found`
- [ ] **Salle** *(avec `room-resource`)* : changer les dates remplace la réservation, supprimer l'événement la passe à `ANNULEE`

---

## 7. Points à connaître pendant la démonstration

1. **Swagger et CORS :**
   - Le portail unifié de la Gateway (`http://localhost:8089/swagger-ui.html`) demande un jeton : dans un navigateur, il répond `401`. Utiliser le Swagger direct d'`event` et son bouton **Authorize** (coller le jeton sans le mot `Bearer`).
   - `OpenAPIConfig` configure `.url("../")` pour permettre l'exécution via le préfixe `/event` de la Gateway.
   - Pour tester à travers la Gateway, utiliser **Postman** (`http://localhost:8089/event/...`), **`Invoke-WebRequest`** (PowerShell) ou **`curl`**, toujours avec le jeton.

2. **Validation stricte des dates (`EvenementRequest`) :**
   - `dateDebut` et `dateFin` sont obligatoires (`@NotNull`, format ISO-8601 `yyyy-MM-ddTHH:mm:ss`).
   - La méthode `@AssertTrue isDateFinAfterDateDebut()` impose que `dateFin` soit **strictement postérieure** (`dateFin.isAfter(dateDebut)`) à `dateDebut` (des dates égales ou inversées renvoient `400 Bad Request`).

3. **État de la vérification de la Salle (`Room & Resource`) et suppression du Club :**
   - **Club :** la gestion des clubs (`clubId`, `/api/clubs`) a été entièrement retirée du microservice `event`.
   - **`salleId` (Room & Resource) :** champ optionnel. Si `salleId` est `null`, aucun appel externe n'est effectué. Si `salleId` est fourni (`room.validation.enabled=true`), `event` appelle `room-resource` via OpenFeign (`404` → `400`, indisponible → `409`, service éteint → `503`) et annule la création en base en cas d'échec.

4. **Différence `POST` vs `PUT` vs `PATCH` :**
   - **`POST`** : crée une nouvelle ressource (`/api/events` ou `/api/events/{id}/registrations`) → retourne **`201 Created`** + header `Location`.
   - **`PUT`** : met à jour l'ensemble des champs modifiables d'un événement existant (`/api/events/{id}`), sans changer son statut.
   - **`PATCH`** : applique une transition partielle et ciblée d'état (`/api/events/{id}/publish` → `PUBLIE`, `/api/events/{id}/cancel` → `ANNULE`).
