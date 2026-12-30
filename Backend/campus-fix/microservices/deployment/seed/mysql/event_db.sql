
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

CREATE DATABASE /*!32312 IF NOT EXISTS*/ `event_db` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci */;

USE `event_db`;
DROP TABLE IF EXISTS `club`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `club` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `nom` varchar(255) NOT NULL,
  `description` varchar(2000) DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

/*!40000 ALTER TABLE `club` DISABLE KEYS */;
INSERT INTO `club` (`id`, `nom`, `description`) VALUES (1,'Club Informatique','Organisation des événements informatiques');
/*!40000 ALTER TABLE `club` ENABLE KEYS */;
DROP TABLE IF EXISTS `evenements`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `evenements` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `capacite_max` int(11) NOT NULL,
  `club_id` bigint(20) DEFAULT NULL,
  `date_debut` datetime(6) NOT NULL,
  `date_fin` datetime(6) NOT NULL,
  `description` varchar(2000) DEFAULT NULL,
  `organisateur_id` bigint(20) NOT NULL,
  `salle_id` bigint(20) DEFAULT NULL,
  `statut` enum('ANNULE','BROUILLON','PUBLIE','TERMINE') NOT NULL,
  `titre` varchar(255) NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=15 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

/*!40000 ALTER TABLE `evenements` DISABLE KEYS */;
INSERT INTO `evenements` (`id`, `capacite_max`, `club_id`, `date_debut`, `date_fin`, `description`, `organisateur_id`, `salle_id`, `statut`, `titre`) VALUES (2,30,1,'2026-12-17 13:00:00.000000','2026-12-17 16:00:00.000000','Atelier pratique d\'initiation aux microservices avec Spring Boot et Spring Cloud.',11,102,'PUBLIE','Atelier Spring Boot & Microservices');
INSERT INTO `evenements` (`id`, `capacite_max`, `club_id`, `date_debut`, `date_fin`, `description`, `organisateur_id`, `salle_id`, `statut`, `titre`) VALUES (3,30,1,'2026-12-05 08:00:00.000000','2026-12-05 10:00:00.000000','Présentation de la sécurité informatique',2,102,'PUBLIE','cybersécurité');
INSERT INTO `evenements` (`id`, `capacite_max`, `club_id`, `date_debut`, `date_fin`, `description`, `organisateur_id`, `salle_id`, `statut`, `titre`) VALUES (4,1,0,'2026-12-03 20:17:30.000000','2028-12-03 20:17:30.000000','string',0,0,'BROUILLON','nouveauu');
INSERT INTO `evenements` (`id`, `capacite_max`, `club_id`, `date_debut`, `date_fin`, `description`, `organisateur_id`, `salle_id`, `statut`, `titre`) VALUES (14,30,1,'2026-12-06 08:00:00.000000','2026-12-06 10:00:00.000000','Initiation à la programmation des robots',2,102,'BROUILLON','Atelier Robotique');
/*!40000 ALTER TABLE `evenements` ENABLE KEYS */;
DROP TABLE IF EXISTS `participations`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `participations` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `date_participation` datetime(6) NOT NULL,
  `evenement_id` bigint(20) NOT NULL,
  `statut` enum('ANNULE','INSCRIT') NOT NULL,
  `utilisateur_id` bigint(20) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_evenement_utilisateur` (`evenement_id`,`utilisateur_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

/*!40000 ALTER TABLE `participations` DISABLE KEYS */;
/*!40000 ALTER TABLE `participations` ENABLE KEYS */;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

