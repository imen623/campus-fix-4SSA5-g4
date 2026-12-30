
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

CREATE DATABASE /*!32312 IF NOT EXISTS*/ `lostfound_db` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci */;

USE `lostfound_db`;
DROP TABLE IF EXISTS `declarations`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `declarations` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `categorie` enum('AUTRE','BIJOU','CLE','DOCUMENT','ELECTRONIQUE','LIVRE','SAC','VETEMENT') NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `date_evenement` date DEFAULT NULL,
  `description` text DEFAULT NULL,
  `event_id` bigint(20) DEFAULT NULL,
  `image_url` varchar(500) DEFAULT NULL,
  `lieu` varchar(200) DEFAULT NULL,
  `salle_id` bigint(20) DEFAULT NULL,
  `statut` enum('ARCHIVE','EN_ATTENTE','FERME','RESOLU') NOT NULL,
  `titre` varchar(150) NOT NULL,
  `type_declaration` enum('PERDU','TROUVE') NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `user_id` bigint(20) NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=14 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

/*!40000 ALTER TABLE `declarations` DISABLE KEYS */;
INSERT INTO `declarations` (`id`, `categorie`, `created_at`, `date_evenement`, `description`, `event_id`, `image_url`, `lieu`, `salle_id`, `statut`, `titre`, `type_declaration`, `updated_at`, `user_id`) VALUES (2,'ELECTRONIQUE','2026-12-03 20:17:47.000000','2026-12-04','string',0,'string','string',0,'EN_ATTENTE','string','PERDU','2026-12-04 09:00:05.000000',2);
INSERT INTO `declarations` (`id`, `categorie`, `created_at`, `date_evenement`, `description`, `event_id`, `image_url`, `lieu`, `salle_id`, `statut`, `titre`, `type_declaration`, `updated_at`, `user_id`) VALUES (3,'CLE','2026-12-03 20:17:47.000000','2026-12-03','Trousseau de 3 clés avec porte-clé rouge. Trouvé à la cafétéria du campus.',NULL,NULL,'Cafétéria - RDC',NULL,'EN_ATTENTE','Clés de voiture Volkswagen','TROUVE','2026-12-03 20:17:47.000000',3);
INSERT INTO `declarations` (`id`, `categorie`, `created_at`, `date_evenement`, `description`, `event_id`, `image_url`, `lieu`, `salle_id`, `statut`, `titre`, `type_declaration`, `updated_at`, `user_id`) VALUES (4,'VETEMENT','2026-12-03 20:17:47.000000','2026-11-30','Veste en jean bleue, marque Levi\'s, taille M. Oubliée en salle de cours B201.',NULL,NULL,'Salle B201 - Bloc B',NULL,'FERME','Veste en jean bleue taille M','PERDU','2026-12-04 09:09:04.000000',4);
INSERT INTO `declarations` (`id`, `categorie`, `created_at`, `date_evenement`, `description`, `event_id`, `image_url`, `lieu`, `salle_id`, `statut`, `titre`, `type_declaration`, `updated_at`, `user_id`) VALUES (5,'ELECTRONIQUE','2026-12-03 21:01:55.000000','2026-12-03','string',0,'string','string',0,'EN_ATTENTE','string','PERDU','2026-12-03 21:01:55.000000',1);
INSERT INTO `declarations` (`id`, `categorie`, `created_at`, `date_evenement`, `description`, `event_id`, `image_url`, `lieu`, `salle_id`, `statut`, `titre`, `type_declaration`, `updated_at`, `user_id`) VALUES (6,'ELECTRONIQUE','2026-12-03 21:09:11.000000','2026-12-03','string',0,'string','string',0,'EN_ATTENTE','string','PERDU','2026-12-03 21:09:11.000000',1);
INSERT INTO `declarations` (`id`, `categorie`, `created_at`, `date_evenement`, `description`, `event_id`, `image_url`, `lieu`, `salle_id`, `statut`, `titre`, `type_declaration`, `updated_at`, `user_id`) VALUES (7,'ELECTRONIQUE','2026-12-04 08:58:07.000000','2026-12-04','string',0,'string','string',0,'EN_ATTENTE','string','PERDU','2026-12-04 08:58:07.000000',2);
INSERT INTO `declarations` (`id`, `categorie`, `created_at`, `date_evenement`, `description`, `event_id`, `image_url`, `lieu`, `salle_id`, `statut`, `titre`, `type_declaration`, `updated_at`, `user_id`) VALUES (8,'CLE','2026-12-04 10:32:30.000000','2026-12-03','Trousseau de 3 clés avec porte-clé rouge. Trouvé à la cafétéria du campus.',NULL,NULL,'Cafétéria - RDC',NULL,'EN_ATTENTE','Clés de voiture Volkswagen','TROUVE','2026-12-04 10:32:30.000000',3);
INSERT INTO `declarations` (`id`, `categorie`, `created_at`, `date_evenement`, `description`, `event_id`, `image_url`, `lieu`, `salle_id`, `statut`, `titre`, `type_declaration`, `updated_at`, `user_id`) VALUES (9,'VETEMENT','2026-12-04 11:05:12.000000','2026-11-30','Veste en jean bleue, marque Levi\'s, taille M. Oubliée en salle de cours B201.',NULL,NULL,'Salle B201 - Bloc B',NULL,'EN_ATTENTE','Veste en jean bleue taille M','PERDU','2026-12-04 11:05:12.000000',4);
/*!40000 ALTER TABLE `declarations` ENABLE KEYS */;
DROP TABLE IF EXISTS `reclamations`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `reclamations` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `date_reclamation` datetime(6) NOT NULL,
  `message` text DEFAULT NULL,
  `statut` enum('ACCEPTEE','EN_ATTENTE','REJETEE') NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `user_id` bigint(20) NOT NULL,
  `declaration_id` bigint(20) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKlws5jy5pgb1mg5i2lp84xuswp` (`declaration_id`,`user_id`),
  CONSTRAINT `FKi5b1dswxlx4shkfvy6sa65us4` FOREIGN KEY (`declaration_id`) REFERENCES `declarations` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

/*!40000 ALTER TABLE `reclamations` DISABLE KEYS */;
INSERT INTO `reclamations` (`id`, `date_reclamation`, `message`, `statut`, `updated_at`, `user_id`, `declaration_id`) VALUES (1,'2026-12-03 20:17:47.000000','Je pense que c\'est ma carte. Je peux fournir d\'autres justificatifs d\'identité.','EN_ATTENTE','2026-12-03 20:17:47.000000',5,2);
INSERT INTO `reclamations` (`id`, `date_reclamation`, `message`, `statut`, `updated_at`, `user_id`, `declaration_id`) VALUES (2,'2026-12-03 20:17:47.000000','Ce sont mes clés de voiture. Ma voiture est une VW Golf grise garée au parking B.','EN_ATTENTE','2026-12-03 20:17:47.000000',6,3);
INSERT INTO `reclamations` (`id`, `date_reclamation`, `message`, `statut`, `updated_at`, `user_id`, `declaration_id`) VALUES (3,'2026-12-03 20:17:47.000000','Ces clés ressemblent aux miennes. J\'ai perdu mes clés hier matin.','EN_ATTENTE','2026-12-03 20:17:47.000000',7,3);
INSERT INTO `reclamations` (`id`, `date_reclamation`, `message`, `statut`, `updated_at`, `user_id`, `declaration_id`) VALUES (4,'2026-12-04 08:58:44.000000','string','EN_ATTENTE','2026-12-04 08:58:44.000000',2,3);
/*!40000 ALTER TABLE `reclamations` ENABLE KEYS */;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

