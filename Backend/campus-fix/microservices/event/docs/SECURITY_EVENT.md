# Sécurité du microservice Event (Keycloak)

## 1. Le principe

1. Le client demande un **jeton** (JWT) à Keycloak.
2. Il l'envoie à la Gateway dans l'en-tête `Authorization: Bearer <jeton>`.
3. La **Gateway** (`8089`) vérifie que le jeton est valide, mais ne regarde pas les rôles.
4. **Event** (`8085`) vérifie de nouveau le jeton, puis contrôle le **rôle**.

- **401 Unauthorized** : pas de jeton, ou jeton invalide ou expiré.
- **403 Forbidden** : le jeton est valide, mais le rôle ne suffit pas.

## 2. Rôles par endpoint

| Méthode | Endpoint | Accès |
|---|---|---|
| `GET` | `/api/events` | Public |
| `GET` | `/api/events/{id}` | Public |
| `POST` | `/api/events` | `RESPONSABLE_EVENEMENT` ou `ADMIN` |
| `PUT`, `DELETE` | `/api/events/{id}` | `RESPONSABLE_EVENEMENT` ou `ADMIN` |
| `PATCH` | `/api/events/{id}/publish` et `/cancel` | `RESPONSABLE_EVENEMENT` ou `ADMIN` |
| `POST` | `/api/events/{id}/registrations` | `ETUDIANT` ou `ADMIN` |
| `DELETE` | `/api/events/{id}/registrations/{utilisateurId}` | `ETUDIANT` ou `ADMIN` |
| `GET` | `/api/events/{id}/registrations` | Tout utilisateur connecté |
| `GET` | `/api/events/users/{utilisateurId}/registrations` | Tout utilisateur connecté |
| `GET` | `/actuator/health`, `/v3/api-docs`, `/swagger-ui.html` | Public |

### Pourquoi des endpoints publics ?

- `GET /api/events` et `GET /api/events/{id}` : `training-workshop` les appelle sans jeton. Ils ne contiennent pas la liste des inscrits.
- Swagger et `/v3/api-docs` : documentation de l'API.
- `/actuator/health` : vérifier que le service fonctionne (Docker, supervision).

« Public » concerne un appel **direct** à Event. Via la Gateway, un jeton reste demandé pour tous ces endpoints.

Même sur un endpoint public, un jeton **invalide** envoyé dans la requête donne `401`.

## 3. Configuration

| Variable | Valeur par défaut | Rôle |
|---|---|---|
| `SECURITY_ENABLED` | `true` | `false` désactive tous les contrôles (développement uniquement) |
| `KEYCLOAK_ISSUER_URI` | `http://localhost:8180/realms/campus-fix` | Realm qui signe les jetons |
| `KEYCLOAK_AUDIENCE` | `campusfix-api` | Audience attendue dans le jeton |

Désactiver la sécurité dans le terminal où Event sera lancé :

```powershell
$env:SECURITY_ENABLED = "false"
```

La Gateway continue de demander un jeton : cet interrupteur n'agit que sur Event.

## 4. Obtenir un jeton (PowerShell)

Le client `campusfix-postman` du realm utilise le mode *client credentials*. Son secret se trouve dans Keycloak (*Clients > campusfix-postman > Credentials*). **Ne jamais l'écrire dans un fichier du projet.**

Saisir le secret. Il reste dans une variable d'environnement de ce terminal :

```powershell
$env:KEYCLOAK_CLIENT_SECRET = Read-Host "Secret du client"
```

Demander le jeton :

```powershell
$token = (Invoke-RestMethod -Method Post -Uri "http://localhost:8180/realms/campus-fix/protocol/openid-connect/token" -Body @{ grant_type = "client_credentials"; client_id = "campusfix-postman"; client_secret = $env:KEYCLOAK_CLIENT_SECRET }).access_token
```

Préparer l'en-tête :

```powershell
$headers = @{ Authorization = "Bearer $token" }
```

Appeler Event via la Gateway :

```powershell
Invoke-RestMethod -Uri "http://localhost:8089/event/api/events" -Headers $headers
```

Un jeton expire après quelques minutes. En cas de `401`, en demander un nouveau.

### Rôles du client de test

Le rôle doit être à deux endroits dans Keycloak : attribué au compte de service du client (*Service accounts roles*) **et** autorisé dans son scope (*Client scopes > campusfix-postman-dedicated > Scope*).

Le realm fourni par l'équipe (`intervention/keycloak/campus-fix-realm.json`) n'autorise que `TECHNICIEN`, `RESPONSABLE_MAINTENANCE` et `ADMIN` pour ce client. Donc :

- avec `ADMIN`, tous les endpoints d'Event sont utilisables ;
- pour tester `ETUDIANT` ou `RESPONSABLE_EVENEMENT`, il faut d'abord ajouter ces rôles au scope du client.

## 5. Relais du jeton vers Room & Resource

Quand Event réserve ou libère une salle, `RoomResourceFeignConfiguration` recopie le jeton reçu dans l'appel à `room-resource`. Sans jeton, l'appel part normalement, sans en-tête `Authorization`.

## 6. Avec Docker

Dans un conteneur, `localhost` désigne le conteneur lui-même. Event ne peut donc pas joindre Keycloak sur `localhost:8180`, alors que les jetons demandés depuis le PC portent cette adresse comme émetteur (`iss`).

Il faut garder `KEYCLOAK_ISSUER_URI` identique à l'émetteur du jeton, et donner à part l'adresse des clés de Keycloak :

```text
KEYCLOAK_ISSUER_URI=http://localhost:8180/realms/campus-fix
SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_JWKSETURI=http://host.docker.internal:8180/realms/campus-fix/protocol/openid-connect/certs
```

## 7. Limite connue

Event vérifie le rôle, mais pas l'identité : un étudiant connecté peut envoyer l'`utilisateurId` d'un autre étudiant pour l'inscrire ou le désinscrire. Pour l'empêcher, il faudrait relier le compte Keycloak à l'utilisateur du service `user`.

## 8. Tests automatiques

- `EventSecurityTest` : 401, 403, 2xx et endpoints publics, sécurité activée.
- `EventSecurityDisabledTest` : comportement avec `event.security.enabled=false`.
- `RoomResourceFeignConfigurationTest` : relais du jeton.
