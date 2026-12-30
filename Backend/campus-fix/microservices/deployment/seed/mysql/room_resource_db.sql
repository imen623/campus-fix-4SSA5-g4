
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

CREATE DATABASE /*!32312 IF NOT EXISTS*/ `room_resource_db` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci */;

USE `room_resource_db`;
DROP TABLE IF EXISTS `reservation`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `reservation` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `date_creation` datetime(6) NOT NULL,
  `date_debut` datetime(6) NOT NULL,
  `date_fin` datetime(6) NOT NULL,
  `event_id` bigint(20) DEFAULT NULL,
  `motif` varchar(255) NOT NULL,
  `statut` enum('ANNULEE','CONFIRMEE','EN_ATTENTE','REFUSEE') NOT NULL,
  `user_id` bigint(20) NOT NULL,
  `created_by` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

/*!40000 ALTER TABLE `reservation` DISABLE KEYS */;
INSERT INTO `reservation` (`id`, `date_creation`, `date_debut`, `date_fin`, `event_id`, `motif`, `statut`, `user_id`, `created_by`) VALUES (1,'2026-12-04 09:39:13.000000','2026-12-05 08:00:00.000000','2026-12-05 10:00:00.000000',13,'Evenement : Atelier Spring Boot','EN_ATTENTE',2,NULL);
INSERT INTO `reservation` (`id`, `date_creation`, `date_debut`, `date_fin`, `event_id`, `motif`, `statut`, `user_id`, `created_by`) VALUES (2,'2026-12-04 10:09:44.000000','2026-12-06 08:00:00.000000','2026-12-06 10:00:00.000000',14,'Evenement : Atelier Robotique','EN_ATTENTE',2,NULL);
/*!40000 ALTER TABLE `reservation` ENABLE KEYS */;
DROP TABLE IF EXISTS `reservation_ressource`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `reservation_ressource` (
  `reservation_id` bigint(20) NOT NULL,
  `ressource_id` bigint(20) NOT NULL,
  PRIMARY KEY (`reservation_id`,`ressource_id`),
  KEY `FKn0lbe1538b49ob0pgwunhmpbo` (`ressource_id`),
  CONSTRAINT `FKaf4lwdupg92oq2t0cjsyjsy4s` FOREIGN KEY (`reservation_id`) REFERENCES `reservation` (`id`),
  CONSTRAINT `FKn0lbe1538b49ob0pgwunhmpbo` FOREIGN KEY (`ressource_id`) REFERENCES `ressource` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

/*!40000 ALTER TABLE `reservation_ressource` DISABLE KEYS */;
INSERT INTO `reservation_ressource` (`reservation_id`, `ressource_id`) VALUES (1,102);
INSERT INTO `reservation_ressource` (`reservation_id`, `ressource_id`) VALUES (2,102);
/*!40000 ALTER TABLE `reservation_ressource` ENABLE KEYS */;
DROP TABLE IF EXISTS `ressource`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `ressource` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `capacite` int(11) DEFAULT NULL,
  `categorie` varchar(255) NOT NULL,
  `code_inventaire` varchar(255) DEFAULT NULL,
  `description` varchar(1000) DEFAULT NULL,
  `localisation` varchar(255) NOT NULL,
  `nom` varchar(255) NOT NULL,
  `statut` enum('ACTIVE','EN_MAINTENANCE','INACTIVE') NOT NULL,
  `type` enum('EQUIPEMENT','SALLE') NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=104 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

/*!40000 ALTER TABLE `ressource` DISABLE KEYS */;
INSERT INTO `ressource` (`id`, `capacite`, `categorie`, `code_inventaire`, `description`, `localisation`, `nom`, `statut`, `type`) VALUES (102,50,'Salle de cours','SALLE-102','Salle disponible pour les evenements','Bloc A - Etage 1','Sall','ACTIVE','SALLE');
INSERT INTO `ressource` (`id`, `capacite`, `categorie`, `code_inventaire`, `description`, `localisation`, `nom`, `statut`, `type`) VALUES (103,50,'Salle de cours','SALLE-102','Salle disponible pour les evenements','Bloc A - Etage 1','Salle ','ACTIVE','SALLE');
/*!40000 ALTER TABLE `ressource` ENABLE KEYS */;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

