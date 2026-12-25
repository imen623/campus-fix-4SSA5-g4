# GreenCampus : phases et essais

Le microservice genere un CSV pour une journee passee (hier par defaut, fuseau Africa/Tunis).
Les evenements et reservations viennent des services existants ; seules les consommations sont simulees.
L'analyse compare chaque consommation a son seuil. Aucun Python, ML ou RabbitMQ.

## Phase 1 — Socle et securite

Java 17, Spring Boot 4.1.2, MongoDB, Eureka et OAuth2 Resource Server.
La configuration est dans `src/main/resources/application.properties` et les variables dans `.env.example`.
Le fichier `.env.example` sert de reference : il n'est pas charge automatiquement.

Verification sans MongoDB : `mvn test`. Les depots, le decodeur JWT et les services externes sont simules dans les tests.
Les tests couvrent les roles, les erreurs HTTP, le relais du Bearer et le chargement des couches.

## Phase 2 — Profils, CSV et historique

Collections : `profils_equipements`, `bilans_journaliers`, `alertes_ecologiques`.
Un profil est partage par toutes les ressources ayant la meme categorie, normalisee en majuscules.
Son seuil est exprime en kWh pour une heure d'utilisation : seuil de la ligne = seuil horaire × duree retenue.
La consommation de demonstration est simulee de facon reproductible autour de ce seuil.

Une ligne represente un equipement explicitement reserve, dans une reservation liee a un evenement.
Un identifiant de ressource represente une unite : aucune quantite n'est inventee.
Les horaires sont limites a l'intersection evenement / reservation / journee.
Les evenements BROUILLON ou ANNULE et les reservations non CONFIRMEE sont exclus.
Un evenement PUBLIE dont les horaires sont passes reste exploitable : Event ne le marque pas automatiquement TERMINE.
Les dates sans fuseau des API existantes sont interpretees selon `CAMPUS_TIME_ZONE` (Africa/Tunis par defaut).

Le CSV est UTF-8, separe par des virgules, avec des decimales utilisant le point :

```csv
date,evenementId,reservationId,equipementId,categorie,debut,fin,dureeHeures,consommationSimuleeKwh,seuilNormalKwh,origine
```

Taille maximale : 2 Mo et 10000 lignes. Chaque ligne doit porter l'origine `SIMULEE`.
Le fichier doit couvrir la journee complete ; les doublons, seuils incoherents, equipements inconnus,
chevauchements et profils manquants sont rejetes avant toute ecriture.
Les consommations positives peuvent etre modifiees pour illustrer une anomalie lors de la demonstration.
Une consommation egale au seuil est normale ; une valeur superieure cree une alerte.

L'historique conserve les valeurs et seuils utilises au moment de l'import.
Un reimport identique conserve le bilan et le traitement des alertes ; un contenu different pour la meme date retourne 409.
Les details peuvent etre filtres par evenement, equipement et salle presente dans la reservation.
La salle ne permet pas d'inferer la localisation physique d'un equipement : Room ne fournit pas cette relation.

## Phase 3 — Essais complets, a effectuer plus tard

Aucun MongoDB n'est installe ou demarre par ce projet. Il faudra disposer de :

- MongoDB avec un replica set (un seul membre `rs0` suffit en local), pour enregistrer atomiquement bilan et alertes ;
- Keycloak, realm partage `campus-fix`, audience `campusfix-api` ;
- Event et Room & Resource avec des reservations confirmees contenant explicitement des equipements ;
- Eureka, ou les URL directes `EVENT_SERVICE_URL` et `ROOM_RESOURCE_SERVICE_URL` ;
- Gateway pour verifier l'acces via `/greencampus/**`.

Pour une future base locale avec Docker, les commandes suivantes sont a lancer manuellement :

```powershell
docker run -d --name greencampus-mongo -p 127.0.0.1:27017:27017 mongo:8.0 --replSet rs0 --bind_ip_all
docker exec greencampus-mongo mongosh --quiet --eval "rs.initiate({_id:'rs0',members:[{_id:0,host:'localhost:27017'}]})"
docker exec greencampus-mongo mongosh --quiet --eval "db.hello().isWritablePrimary"
```

Attendre que la derniere commande renvoie `true` avant de lancer l'application.
Les tests MongoDB reels sont desactives par defaut. Pour verifier plus tard le commit, le rollback
et la precision des decimales dans une base de test dediee :

```powershell
$env:GREENCAMPUS_TEST_MONGODB_URI = 'mongodb://localhost:27017/campusfix_greencampus_test?replicaSet=rs0&directConnection=true'
mvn '-Dtest=MongoPersistenceIntegrationTests' test
Remove-Item Env:GREENCAMPUS_TEST_MONGODB_URI
```

Ces tests ne creent et ne suppriment que leurs propres documents dans `campusfix_greencampus_test`.
Ces commandes ne remplacent pas la configuration future de Docker Compose.
Elles conviennent aux essais locaux ; les identifiants d'une base distante restent dans les variables d'environnement.

Demarrage : `mvn spring-boot:run`.
Swagger direct : `http://localhost:8095/swagger-ui.html`.
Swagger via Gateway : `http://localhost:8089/greencampus/swagger-ui.html`.

Parcours manuel avec un Bearer ADMIN du realm partage :

1. Creer un profil pour chaque categorie utilisee via `POST /api/profils-equipements`.
2. Telecharger `GET /api/bilans-journaliers/csv` (ou `?date=AAAA-MM-JJ`).
3. Importer ce meme fichier dans `POST /api/bilans-journaliers/import`, champ multipart `file` et meme `date` si explicite.
4. Consulter `GET /api/bilans-journaliers` puis `GET /api/bilans-journaliers/{date}`.
5. Filtrer `GET /api/bilans-journaliers/{date}/lignes?evenementId=...&equipementId=...&salleId=...`.
6. Consulter `GET /api/alertes?date=...&statut=OUVERTE` et traiter une alerte avec `PATCH /api/alertes/{id}/traiter`.
7. Reimporter le CSV : aucun doublon et aucune reouverture d'alerte.

Le role RESPONSABLE_MAINTENANCE peut lire profils, historique et alertes, puis traiter une alerte.
Il ne peut pas generer/importer le CSV ni modifier les profils. Sans jeton : 401 ; role insuffisant : 403.

Verifier aussi les echecs : jour courant/futur (400), CSV invalide (400), fichier trop volumineux (413),
donnees metier incompletes (422), journee deja importee differente (409), service distant indisponible (503).
La reservation creee automatiquement par Event ne contient actuellement que la salle : associer explicitement
les equipements dans Room & Resource avant l'analyse, sinon GreenCampus signale les reservations incompletes (422).

## Phase 4 — Packaging Docker

`mvn verify` produit `target/greencampus.jar` et execute les tests sans services externes.
`docker build -t campusfix/greencampus:local .` construit l'image avec son JDK 17 puis un runtime non-root.
Configurer `MONGODB_URI`, `EUREKA_URL` et `KEYCLOAK_ISSUER_URI` pour les adresses accessibles depuis le conteneur.
Pour un replica set local a un membre expose depuis l'hote, ajouter `directConnection=true` a l'URI si necessaire.

Aucun frontend, Docker Compose ou CI/CD n'est inclus.
