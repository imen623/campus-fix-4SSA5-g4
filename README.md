# Campus-Fix

Projet Web distribué — **4SSA5, groupe 4**. Gestion de la maintenance, des interventions, des événements, des ressources, des formations, des objets trouvés et du suivi énergétique GreenCampus.

## Stack et organisation

- Backend : Java / Spring Boot, Spring Cloud Gateway, Eureka, OpenFeign, RabbitMQ, MySQL et MongoDB.
- Frontend : **React / TypeScript / Vite**.
- Authentification : Keycloak ; documentation API : Swagger / OpenAPI ; déploiement : Docker Compose.
- `Backend/campus-fix/microservices/` : applications Spring Boot ; `Frontend/` : application Web ; `Documentation/` : conception, diagrammes et livrables.

## Lancement local sans Docker

Prérequis : JDK 21 ou supérieur (modules ciblant Java 17/21), Maven et Node.js 22+. Pour Keycloak installé séparément, utiliser le JDK demandé par sa distribution.

1. Démarrer MySQL sur `3306`, RabbitMQ sur `5672` et MongoDB sur `27017`, avec le replica set **`rs0`** pour les transactions GreenCampus.
2. Démarrer Keycloak sur `8180`, importer le realm depuis `Backend/campus-fix/keycloak/realm-export.json`, puis configurer les comptes ci-dessous. Depuis le dossier d’installation Keycloak :

   ```powershell
   .\bin\kc.bat start-dev --http-port=8180
   ```

3. Lancer **Eureka**, puis **User**, les services métier souhaités et **Gateway**, depuis IntelliJ ou avec cette commande dans le dossier de chaque microservice :

   ```powershell
   mvn.cmd spring-boot:run
   ```

   Pour maintenance/interventions : lancer `user`, `maintenance`, `intervention` et `room-resource`. GreenCampus utilise aussi `event` et `room-resource`. Les adresses locales figurent dans les `application.properties` ; adapter les identifiants MySQL à l’installation. Tous les services doivent pointer vers Eureka : `http://localhost:8761/eureka/`.
4. Dans un nouveau terminal, depuis la racine du dépôt :

   ```powershell
   cd Frontend
   npm.cmd ci
   npm.cmd run dev
   ```

   Les valeurs par défaut de `Frontend/.env.example` utilisent la Gateway `8089`, Keycloak `8180`, le realm `campus-fix` et le client `campusfix-frontend`.

## Lancement avec Docker Compose

Depuis la racine, compiler les JAR avant de construire les images : les Dockerfile Java copient les fichiers `target/`.

```powershell
cd Backend/campus-fix
if (-not (Test-Path .env)) { Copy-Item .env.example .env }
Get-ChildItem .\microservices -Directory | ForEach-Object {
    $pom = Join-Path $_.FullName 'pom.xml'
    if (Test-Path $pom) {
        mvn.cmd -f $pom '-Dmaven.test.skip=true' package
        if ($LASTEXITCODE -ne 0) { throw "Compilation interrompue : $pom" }
    }
}
docker compose up -d --build
docker compose ps
```

Compose initialise les dépendances, le replica set MongoDB et le realm Keycloak avec les comptes de démonstration. Il charge la copie des bases locales dans les bases vides, avant de lancer les services. Les bases déjà remplies sont conservées, dans des volumes. Pour arrêter les conteneurs : `docker compose stop`. Choisir un mode de lancement pour éviter les conflits de ports.

## Retrouver les données locales sur Killercoda

La copie des **7 bases MySQL et de MongoDB GreenCampus** est incluse dans `Backend/campus-fix/microservices/deployment/seed/`. Inclure ce dossier, le Compose et ce README dans le commit/push habituel.

Sur Killercoda, choisir l'environnement **Ubuntu 4 GB**, cloner ou mettre à jour le dépôt, puis lancer depuis sa racine :

```bash
bash Backend/campus-fix/microservices/deployment/start-killercoda.sh
```

Ce script compile les services sans tests, construit les images, adapte les adresses Keycloak et recharge automatiquement les données dans les bases vides. Ouvrir le lien **Application** affiché à la fin, puis se connecter avec **`admin-campus` / `azerty`**. Les autres comptes du tableau ci-dessous utilisent aussi `azerty` dans cette copie ; leurs identifiants Keycloak sont conservés pour garder les liens avec les données.

Pour mettre à jour la copie après une modification des données sur ton PC, exécuter localement, depuis la racine du dépôt, puis refaire le commit/push :

```powershell
.\Backend\campus-fix\microservices\deployment\export-local-data.ps1
```

L'export lit MySQL local et MongoDB, sans les modifier. Les volumes conservent les changements pendant la session Killercoda ; une nouvelle session repart de la copie incluse dans Git. Un `git push` seul ne copie pas une base en cours d'exécution.

## Ports et accès

| Composant | Local | Docker : port publié sur l’hôte |
|---|---:|---:|
| Frontend | 3000 | 3000 |
| Gateway | 8089 | 8089 |
| Eureka | 8761 | 8761 |
| Keycloak | 8180 | 8180 |
| User | 8087 | 8087 |
| Intervention | **8098** | **8088** |
| Maintenance | **8088** | **8091** |
| Room Resource | 8086 | 8086 |
| Event | 8085 | 8085 |
| Lost & Found | 8084 | 8084 |
| Training & Workshop | 8083 | 8083 |
| GreenCampus | 8099 | 8099 |
| RabbitMQ / interface de gestion | 5672 / 15672 | 5672 / 15672 |
| MySQL | 3306 | Interne au réseau Docker |
| MongoDB | 27017 | Interne au réseau Docker |

- Application : [localhost:3000](http://localhost:3000).
- Services enregistrés : [Eureka](http://localhost:8761).
- Documentation API centralisée avec connexion Keycloak : [Swagger Gateway](http://localhost:8089/swagger-ui.html).
- Administration : [Keycloak](http://localhost:8180/admin/) et [RabbitMQ](http://localhost:15672).

## Comptes de démonstration

La copie Docker/Killercoda crée les comptes ci-dessous dans le realm **`campus-fix`** avec le mot de passe **`azerty`**. Pour une installation native neuve utilisant seulement `keycloak/realm-export.json`, créer ces comptes et leurs rôles dans Keycloak.

| Identifiant | Rôle |
|---|---|
| `admin-campus` | `ADMIN` |
| `responsable-maintenance` | `RESPONSABLE_MAINTENANCE` |
| `mohamed`, `ahmed` | `TECHNICIEN` |
| `ali` | `ETUDIANT` |
| `responsable-evenement` | `RESPONSABLE_EVENEMENT` |
| `gestionnaire-parking` | `GESTIONNAIRE_PARKING` |
| `gestionnaire-objets` | `GESTIONNAIRE_OBJETS_TROUVES` |

Les comptes locaux gardent leurs mots de passe Keycloak. La copie de démonstration utilise `azerty` et conserve le lien de chaque fiche **User** : `keycloakId = sub` du jeton. Les clients utilisés sont `campusfix-frontend` et `campusfix-gateway`, avec l’audience API `campusfix-api`.

Pour des volumes Docker neufs, `.env.example` initialise la console Keycloak avec **`admin` / `admin`** dans le realm `master`, RabbitMQ avec **`guest` / `guest`** et MySQL avec **`root` sans mot de passe**. Ces valeurs sont destinées à la démonstration locale.

## Écarts et évolutions depuis la conception de validation 1

| Axe | Mise en œuvre actuelle |
|---|---|
| Communication synchrone | Appels REST avec **OpenFeign et Eureka** : Intervention consulte User ; GreenCampus consulte Event et Room Resource. La Gateway centralise les accès API et les jetons sont propagés entre services. |
| Communication asynchrone | **RabbitMQ** transmet les changements de statut Intervention vers Maintenance après validation de la transaction, via `interventionQueue`. La liaison métier est `signalementId = idTicket`. |
| Keycloak | Authentification centralisée, JWT vérifiés par la Gateway et les microservices, rôles métier et connexion frontend **Authorization Code + PKCE**. L’identité Keycloak est liée au profil User. |
| Docker | Déploiement **Compose** des applications et dépendances, bases MySQL séparées, MongoDB en replica set, volumes persistants et configuration des adresses internes. Les images Java utilisent les JAR compilés localement. |

## Travail en équipe

`main` est la branche stable. Les composants sont développés sur des branches dédiées, puis intégrés par Pull Requests. Les diagrammes et autres livrables se trouvent dans `Documentation/`.
