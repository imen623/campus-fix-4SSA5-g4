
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

CREATE DATABASE /*!32312 IF NOT EXISTS*/ `training_db` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci */;

USE `training_db`;
DROP TABLE IF EXISTS `formations`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `formations` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `categorie` enum('LANGUES','OUTILS','SOFT_SKILLS') NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `description` text DEFAULT NULL,
  `duree_heures` int(11) NOT NULL,
  `niveau` enum('AVANCE','DEBUTANT','INTERMEDIAIRE') NOT NULL,
  `statut` enum('ACTIVE','ARCHIVEE') NOT NULL,
  `titre` varchar(150) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

/*!40000 ALTER TABLE `formations` DISABLE KEYS */;
INSERT INTO `formations` (`id`, `categorie`, `created_at`, `description`, `duree_heures`, `niveau`, `statut`, `titre`, `updated_at`) VALUES (1,'OUTILS','2026-12-03 21:10:51.000000','Atelier pratique sur les microservices avec Spring Boot et Eureka',12,'INTERMEDIAIRE','ARCHIVEE','Introduction a Spring Cloud','2026-12-03 21:45:46.000000');
INSERT INTO `formations` (`id`, `categorie`, `created_at`, `description`, `duree_heures`, `niveau`, `statut`, `titre`, `updated_at`) VALUES (2,'OUTILS','2026-12-03 21:10:51.000000','Conteneurisation d\'applications Spring Boot et orchestration multi-services.',16,'AVANCE','ACTIVE','Docker & Microservices Spring Boot','2026-12-03 21:10:51.000000');
INSERT INTO `formations` (`id`, `categorie`, `created_at`, `description`, `duree_heures`, `niveau`, `statut`, `titre`, `updated_at`) VALUES (3,'LANGUES','2026-12-03 21:10:51.000000','Preparation a la redaction technique et aux presentations professionnelles.',20,'DEBUTANT','ACTIVE','Anglais Technique Professionnel','2026-12-03 21:10:51.000000');
INSERT INTO `formations` (`id`, `categorie`, `created_at`, `description`, `duree_heures`, `niveau`, `statut`, `titre`, `updated_at`) VALUES (4,'LANGUES','2026-12-03 21:42:53.000000','Atelier pratique sur les microservices avec Spring Boot et Eureka',12,'INTERMEDIAIRE','ACTIVE','Introduction a Spring Cloud','2026-12-04 09:54:27.000000');
/*!40000 ALTER TABLE `formations` ENABLE KEYS */;
DROP TABLE IF EXISTS `inscriptions`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `inscriptions` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `date_inscription` datetime(6) NOT NULL,
  `statut` enum('ANNULEE','CONFIRMEE','EN_ATTENTE','LISTE_ATTENTE') NOT NULL,
  `user_id` bigint(20) NOT NULL,
  `session_id` bigint(20) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_inscription_session_user` (`session_id`,`user_id`),
  CONSTRAINT `FK45ict5gy5rr2v5mp0od9r9n06` FOREIGN KEY (`session_id`) REFERENCES `sessions` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

/*!40000 ALTER TABLE `inscriptions` DISABLE KEYS */;
INSERT INTO `inscriptions` (`id`, `date_inscription`, `statut`, `user_id`, `session_id`) VALUES (1,'2026-11-30 21:10:51.000000','ANNULEE',1,1);
INSERT INTO `inscriptions` (`id`, `date_inscription`, `statut`, `user_id`, `session_id`) VALUES (2,'2026-12-01 21:10:51.000000','CONFIRMEE',2,1);
INSERT INTO `inscriptions` (`id`, `date_inscription`, `statut`, `user_id`, `session_id`) VALUES (4,'2026-12-03 16:10:51.000000','ANNULEE',3,4);
INSERT INTO `inscriptions` (`id`, `date_inscription`, `statut`, `user_id`, `session_id`) VALUES (5,'2026-12-04 09:45:12.000000','CONFIRMEE',5,1);
INSERT INTO `inscriptions` (`id`, `date_inscription`, `statut`, `user_id`, `session_id`) VALUES (6,'2026-12-04 11:17:52.000000','CONFIRMEE',4,4);
/*!40000 ALTER TABLE `inscriptions` ENABLE KEYS */;
DROP TABLE IF EXISTS `presences`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `presences` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `date_seance` date NOT NULL,
  `remarque` varchar(500) DEFAULT NULL,
  `statut` enum('ABSENT','EXCUSE','PRESENT','RETARD') NOT NULL,
  `inscription_id` bigint(20) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_presence_inscription_date` (`inscription_id`,`date_seance`),
  CONSTRAINT `FKs9ux8ug4w7hn2s0tmr3n8xc5q` FOREIGN KEY (`inscription_id`) REFERENCES `inscriptions` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

/*!40000 ALTER TABLE `presences` DISABLE KEYS */;
/*!40000 ALTER TABLE `presences` ENABLE KEYS */;
DROP TABLE IF EXISTS `sessions`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `sessions` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `capacite_max` int(11) NOT NULL,
  `date_debut` date NOT NULL,
  `date_fin` date NOT NULL,
  `event_id` bigint(20) DEFAULT NULL,
  `formateur_id` bigint(20) NOT NULL,
  `formateur_nom` varchar(150) NOT NULL,
  `heure_debut` time NOT NULL,
  `heure_fin` time NOT NULL,
  `mode` enum('EN_LIGNE','PRESENTIEL') NOT NULL,
  `nb_inscrits` int(11) NOT NULL,
  `salle_id` bigint(20) NOT NULL,
  `statut` enum('ANNULEE','COMPLETE','EN_COURS','OUVERTE','PLANIFIEE','TERMINEE') NOT NULL,
  `formation_id` bigint(20) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKs1ujgdxbnp6j828tafuhn3k4u` (`formation_id`),
  CONSTRAINT `FKs1ujgdxbnp6j828tafuhn3k4u` FOREIGN KEY (`formation_id`) REFERENCES `formations` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

/*!40000 ALTER TABLE `sessions` DISABLE KEYS */;
INSERT INTO `sessions` (`id`, `capacite_max`, `date_debut`, `date_fin`, `event_id`, `formateur_id`, `formateur_nom`, `heure_debut`, `heure_fin`, `mode`, `nb_inscrits`, `salle_id`, `statut`, `formation_id`) VALUES (1,15,'2026-12-03','2026-12-05',NULL,10,'Amira Mansouri','09:00:00','13:00:00','PRESENTIEL',2,101,'EN_COURS',1);
INSERT INTO `sessions` (`id`, `capacite_max`, `date_debut`, `date_fin`, `event_id`, `formateur_id`, `formateur_nom`, `heure_debut`, `heure_fin`, `mode`, `nb_inscrits`, `salle_id`, `statut`, `formation_id`) VALUES (3,25,'2026-12-15','2026-12-17',NULL,11,'Karim Gharbi','18:00:00','20:00:00','EN_LIGNE',0,203,'PLANIFIEE',2);
INSERT INTO `sessions` (`id`, `capacite_max`, `date_debut`, `date_fin`, `event_id`, `formateur_id`, `formateur_nom`, `heure_debut`, `heure_fin`, `mode`, `nb_inscrits`, `salle_id`, `statut`, `formation_id`) VALUES (4,20,'2026-12-10','2026-12-12',1,10,'Amira Mansouri','09:00:00','12:00:00','PRESENTIEL',1,101,'OUVERTE',1);
/*!40000 ALTER TABLE `sessions` ENABLE KEYS */;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

