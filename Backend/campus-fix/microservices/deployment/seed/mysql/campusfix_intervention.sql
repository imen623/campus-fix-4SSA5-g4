
/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!40101 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

CREATE DATABASE /*!32312 IF NOT EXISTS*/ `campusfix_intervention` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci */;

USE `campusfix_intervention`;
DROP TABLE IF EXISTS `codes`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `codes` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `date_creation` datetime(6) DEFAULT NULL,
  `date_miseajour` datetime(6) DEFAULT NULL,
  `description` varchar(2000) NOT NULL,
  `valeur` varchar(255) NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

/*!40000 ALTER TABLE `codes` DISABLE KEYS */;
INSERT INTO `codes` (`id`, `date_creation`, `date_miseajour`, `description`, `valeur`) VALUES (1,'2026-10-05 14:30:00.000000','2026-10-05 14:30:00.000000','Refroidissement insuffisant du climatiseur','CLIM-01');
INSERT INTO `codes` (`id`, `date_creation`, `date_miseajour`, `description`, `valeur`) VALUES (2,'2026-11-05 12:20:00.000000','2026-11-05 12:20:00.000000','Absence de signal HDMI du videoprojecteur','VIDEO-02');
INSERT INTO `codes` (`id`, `date_creation`, `date_miseajour`, `description`, `valeur`) VALUES (3,'2026-11-16 16:45:00.000000','2026-11-16 16:45:00.000000','Prises electriques sans alimentation','ELEC-03');
INSERT INTO `codes` (`id`, `date_creation`, `date_miseajour`, `description`, `valeur`) VALUES (4,'2026-11-09 09:35:00.000000','2026-11-09 09:35:00.000000','Fuite au niveau du raccord sanitaire','PLMB-04');
INSERT INTO `codes` (`id`, `date_creation`, `date_miseajour`, `description`, `valeur`) VALUES (5,'2026-11-12 13:55:00.000000','2026-11-12 13:55:00.000000','Instabilite de la connexion Ethernet RJ45','RESEAU-05');
/*!40000 ALTER TABLE `codes` ENABLE KEYS */;
DROP TABLE IF EXISTS `elements`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `elements` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `date_creation` datetime(6) DEFAULT NULL,
  `date_miseajour` datetime(6) DEFAULT NULL,
  `description` varchar(2000) NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

/*!40000 ALTER TABLE `elements` DISABLE KEYS */;
INSERT INTO `elements` (`id`, `date_creation`, `date_miseajour`, `description`) VALUES (1,'2026-10-05 14:25:00.000000','2026-10-06 10:40:00.000000','Climatiseur mural et filtre - Bloc A, salle A204');
INSERT INTO `elements` (`id`, `date_creation`, `date_miseajour`, `description`) VALUES (2,'2026-11-05 12:15:00.000000','2026-11-06 11:20:00.000000','Videoprojecteur et cable HDMI - Bloc B, salle B105');
INSERT INTO `elements` (`id`, `date_creation`, `date_miseajour`, `description`) VALUES (3,'2026-11-16 16:40:00.000000','2026-11-17 11:00:00.000000','Prises murales et circuit electrique - Bloc C, salle C007');
INSERT INTO `elements` (`id`, `date_creation`, `date_miseajour`, `description`) VALUES (4,'2026-11-09 09:30:00.000000','2026-11-11 17:00:00.000000','Raccord et evacuation sous le lavabo - Bloc H, salle H301');
INSERT INTO `elements` (`id`, `date_creation`, `date_miseajour`, `description`) VALUES (5,'2026-11-12 13:50:00.000000','2026-11-13 15:00:00.000000','Prise murale RJ45 et cable reseau - Bloc M, salle M406');
/*!40000 ALTER TABLE `elements` ENABLE KEYS */;
DROP TABLE IF EXISTS `elements_inspection`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `elements_inspection` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `conformite` bit(1) NOT NULL,
  `remarque` varchar(2000) DEFAULT NULL,
  `valeur` varchar(2000) NOT NULL,
  `code_id` bigint(20) NOT NULL,
  `element_id` bigint(20) NOT NULL,
  `inspection_id` bigint(20) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FK6uqm2bawa7ugostshyitsq365` (`code_id`),
  KEY `FKt52klga0lshusbjywc72swmyj` (`element_id`),
  KEY `FK665golgdsjqw6dxfyjf5ad93x` (`inspection_id`),
  CONSTRAINT `FK665golgdsjqw6dxfyjf5ad93x` FOREIGN KEY (`inspection_id`) REFERENCES `inspections` (`id`),
  CONSTRAINT `FK6uqm2bawa7ugostshyitsq365` FOREIGN KEY (`code_id`) REFERENCES `codes` (`id`),
  CONSTRAINT `FKt52klga0lshusbjywc72swmyj` FOREIGN KEY (`element_id`) REFERENCES `elements` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

/*!40000 ALTER TABLE `elements_inspection` DISABLE KEYS */;
INSERT INTO `elements_inspection` (`id`, `conformite`, `remarque`, `valeur`, `code_id`, `element_id`, `inspection_id`) VALUES (1,0x00,'Constat avant nettoyage du filtre du climatiseur.','Air souffle a 28 degres C pour une consigne de 22 degres C',1,1,1);
INSERT INTO `elements_inspection` (`id`, `conformite`, `remarque`, `valeur`, `code_id`, `element_id`, `inspection_id`) VALUES (2,0x00,'Cable HDMI defectueux suspecte lors du diagnostic.','Aucun signal HDMI sur entree HDMI 1',2,2,2);
INSERT INTO `elements_inspection` (`id`, `conformite`, `remarque`, `valeur`, `code_id`, `element_id`, `inspection_id`) VALUES (3,0x00,'Prises condamnees temporairement en attendant la reparation.','Absence de tension sur deux prises de la salle',3,3,3);
INSERT INTO `elements_inspection` (`id`, `conformite`, `remarque`, `valeur`, `code_id`, `element_id`, `inspection_id`) VALUES (4,0x00,'Controle preliminaire, reparation transferee a une autre equipe.','Traces d humidite et gouttes au raccord du lavabo',4,4,4);
INSERT INTO `elements_inspection` (`id`, `conformite`, `remarque`, `valeur`, `code_id`, `element_id`, `inspection_id`) VALUES (5,0x00,'Tests approfondis prevus lors de l intervention planifiee.','Perte de connexion reseau par intermittence',5,5,5);
/*!40000 ALTER TABLE `elements_inspection` ENABLE KEYS */;
DROP TABLE IF EXISTS `inspections`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `inspections` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `date_creation` datetime(6) DEFAULT NULL,
  `date_inspection` datetime(6) NOT NULL,
  `date_miseajour` datetime(6) DEFAULT NULL,
  `description` varchar(2000) NOT NULL,
  `resultat` enum('A_VERIFIER','CONFORME','NON_CONFORME') NOT NULL,
  `intervention_id` bigint(20) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKfdthsc48gb8hh4i9cyr59g7dn` (`intervention_id`),
  CONSTRAINT `FKfdthsc48gb8hh4i9cyr59g7dn` FOREIGN KEY (`intervention_id`) REFERENCES `interventions` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

/*!40000 ALTER TABLE `inspections` DISABLE KEYS */;
INSERT INTO `inspections` (`id`, `date_creation`, `date_inspection`, `date_miseajour`, `description`, `resultat`, `intervention_id`) VALUES (1,'2026-10-06 09:20:00.000000','2026-10-06 09:20:00.000000','2026-10-06 10:40:00.000000','Diagnostic initial A204 : filtre encrasse et refroidissement insuffisant.','NON_CONFORME',1);
INSERT INTO `inspections` (`id`, `date_creation`, `date_inspection`, `date_miseajour`, `description`, `resultat`, `intervention_id`) VALUES (2,'2026-11-06 10:15:00.000000','2026-11-06 10:15:00.000000','2026-11-06 11:20:00.000000','Diagnostic initial B105 : aucun signal recu via le cable HDMI.','NON_CONFORME',2);
INSERT INTO `inspections` (`id`, `date_creation`, `date_inspection`, `date_miseajour`, `description`, `resultat`, `intervention_id`) VALUES (3,'2026-11-17 09:25:00.000000','2026-11-17 09:25:00.000000','2026-11-17 10:30:00.000000','Controle C007 : deux prises sans tension, recherche de panne en cours.','NON_CONFORME',3);
INSERT INTO `inspections` (`id`, `date_creation`, `date_inspection`, `date_miseajour`, `description`, `resultat`, `intervention_id`) VALUES (4,'2026-11-10 09:00:00.000000','2026-11-10 09:00:00.000000','2026-11-10 10:00:00.000000','Constat preliminaire H301 : traces d humidite sous le lavabo, avant annulation.','A_VERIFIER',4);
INSERT INTO `inspections` (`id`, `date_creation`, `date_inspection`, `date_miseajour`, `description`, `resultat`, `intervention_id`) VALUES (5,'2026-11-13 10:00:00.000000','2026-11-13 10:00:00.000000','2026-11-13 10:30:00.000000','Pre-diagnostic M406 : connexion RJ45 instable, intervention technique planifiee plus tard.','A_VERIFIER',5);
/*!40000 ALTER TABLE `inspections` ENABLE KEYS */;
DROP TABLE IF EXISTS `interventions`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `interventions` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `date_creation` datetime(6) DEFAULT NULL,
  `date_debut` datetime(6) DEFAULT NULL,
  `date_fin` datetime(6) DEFAULT NULL,
  `date_miseajour` datetime(6) DEFAULT NULL,
  `date_planifiee` datetime(6) NOT NULL,
  `demandeur_id` bigint(20) NOT NULL,
  `description` varchar(2000) NOT NULL,
  `equipement_id` bigint(20) NOT NULL,
  `signalement_id` bigint(20) NOT NULL,
  `statut` enum('ANNULEE','EN_COURS','PLANIFIEE','TERMINEE') NOT NULL,
  `technicien_affecte_id` bigint(20) DEFAULT NULL,
  `createur_keycloak_id` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

/*!40000 ALTER TABLE `interventions` DISABLE KEYS */;
INSERT INTO `interventions` (`id`, `date_creation`, `date_debut`, `date_fin`, `date_miseajour`, `date_planifiee`, `demandeur_id`, `description`, `equipement_id`, `signalement_id`, `statut`, `technicien_affecte_id`, `createur_keycloak_id`) VALUES (1,'2026-10-05 14:20:00.000000','2026-10-06 09:10:00.000000','2026-10-06 10:40:00.000000','2026-12-21 18:48:29.000000','2026-10-06 09:00:00.000000',2,'ESPRIT Tunis - Bloc A, salle A204 (2e etage) : le climatiseur ne refroidit plus correctement.',2001,1001,'ANNULEE',3,NULL);
INSERT INTO `interventions` (`id`, `date_creation`, `date_debut`, `date_fin`, `date_miseajour`, `date_planifiee`, `demandeur_id`, `description`, `equipement_id`, `signalement_id`, `statut`, `technicien_affecte_id`, `createur_keycloak_id`) VALUES (2,'2026-11-05 12:10:00.000000','2026-11-06 10:05:00.000000','2026-11-06 11:20:00.000000','2026-12-21 18:50:05.000000','2026-11-06 10:00:00.000000',2,'ESPRIT Tunis - Bloc B, salle B105 (1er etage) : le videoprojecteur ne detecte plus le signal HDMI.',2002,1002,'TERMINEE',3,NULL);
INSERT INTO `interventions` (`id`, `date_creation`, `date_debut`, `date_fin`, `date_miseajour`, `date_planifiee`, `demandeur_id`, `description`, `equipement_id`, `signalement_id`, `statut`, `technicien_affecte_id`, `createur_keycloak_id`) VALUES (3,'2026-11-16 16:35:00.000000','2026-11-17 09:05:00.000000',NULL,'2026-12-29 17:48:50.000000','2026-11-17 09:00:00.000000',4,'ESPRIT Tunis - Bloc C, salle C007 (rez-de-chaussee) : deux prises electriques ne fonctionnent plus.',2003,1003,'TERMINEE',3,NULL);
INSERT INTO `interventions` (`id`, `date_creation`, `date_debut`, `date_fin`, `date_miseajour`, `date_planifiee`, `demandeur_id`, `description`, `equipement_id`, `signalement_id`, `statut`, `technicien_affecte_id`, `createur_keycloak_id`) VALUES (4,'2026-11-09 09:25:00.000000',NULL,NULL,'2026-12-29 23:20:43.000000','2026-11-12 14:00:00.000000',4,'ESPRIT Tunis - Bloc H, salle H301 (3e etage) : fuite sous un lavabo, prise en charge transferee a une autre equipe.',2004,1004,'EN_COURS',3,NULL);
INSERT INTO `interventions` (`id`, `date_creation`, `date_debut`, `date_fin`, `date_miseajour`, `date_planifiee`, `demandeur_id`, `description`, `equipement_id`, `signalement_id`, `statut`, `technicien_affecte_id`, `createur_keycloak_id`) VALUES (5,'2026-11-12 13:45:00.000000',NULL,NULL,'2026-11-13 15:00:00.000000','2027-02-10 09:00:00.000000',2,'ESPRIT Tunis - Bloc M, salle M406 (4e etage) : la connexion Ethernet RJ45 est intermittente.',2005,1005,'PLANIFIEE',3,NULL);
INSERT INTO `interventions` (`id`, `date_creation`, `date_debut`, `date_fin`, `date_miseajour`, `date_planifiee`, `demandeur_id`, `description`, `equipement_id`, `signalement_id`, `statut`, `technicien_affecte_id`, `createur_keycloak_id`) VALUES (7,'2026-12-04 10:57:39.000000',NULL,NULL,'2026-12-29 23:18:05.894612','2028-12-05 09:00:00.000000',2,'Reparation du videoprojecteur de la salle B204.',1,1,'TERMINEE',2,NULL);
/*!40000 ALTER TABLE `interventions` ENABLE KEYS */;
DROP TABLE IF EXISTS `rapports_intervention`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `rapports_intervention` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `date_rapport` datetime(6) NOT NULL,
  `remarques` varchar(2000) DEFAULT NULL,
  `resultat` varchar(2000) NOT NULL,
  `travaux_effectues` varchar(2000) NOT NULL,
  `intervention_id` bigint(20) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKayavc1tb405nxhl6ji24aumfm` (`intervention_id`),
  CONSTRAINT `FKd8jq35gitdq3sqii25vgy1x8w` FOREIGN KEY (`intervention_id`) REFERENCES `interventions` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

/*!40000 ALTER TABLE `rapports_intervention` DISABLE KEYS */;
INSERT INTO `rapports_intervention` (`id`, `date_rapport`, `remarques`, `resultat`, `travaux_effectues`, `intervention_id`) VALUES (1,'2026-10-06 11:00:00.000000','Intervention terminee ; salle A204 de nouveau operationnelle.','Climatiseur remis en service et temperature de fonctionnement normale.','Nettoyage du filtre du climatiseur puis controle du refroidissement.',1);
INSERT INTO `rapports_intervention` (`id`, `date_rapport`, `remarques`, `resultat`, `travaux_effectues`, `intervention_id`) VALUES (2,'2026-11-06 11:40:00.000000','Intervention terminee ; salle B105 operationnelle.','Signal video retabli et projection fonctionnelle.','Remplacement du cable HDMI puis test du videoprojecteur avec un ordinateur.',2);
INSERT INTO `rapports_intervention` (`id`, `date_rapport`, `remarques`, `resultat`, `travaux_effectues`, `intervention_id`) VALUES (3,'2026-11-17 11:15:00.000000','Ne pas utiliser les prises concernees avant controle final.','Travaux toujours en cours ; remise sous tension non validee.','Mise en securite des deux prises et diagnostic initial du circuit.',3);
INSERT INTO `rapports_intervention` (`id`, `date_rapport`, `remarques`, `resultat`, `travaux_effectues`, `intervention_id`) VALUES (4,'2026-11-11 17:00:00.000000','Aucune reparation effectuee par le technicien initialement affecte.','Intervention annulee avant reparation.','Visite de constat et transfert du dossier a l equipe de maintenance des batiments.',4);
INSERT INTO `rapports_intervention` (`id`, `date_rapport`, `remarques`, `resultat`, `travaux_effectues`, `intervention_id`) VALUES (5,'2026-11-13 15:00:00.000000','Rapport preparatoire : aucun remplacement realise.','Intervention planifiee au 10 fevrier 2027 ; reparation non commencee.','Pre-diagnostic de la liaison RJ45 et preparation du controle technique.',5);
/*!40000 ALTER TABLE `rapports_intervention` ENABLE KEYS */;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

