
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

CREATE DATABASE /*!32312 IF NOT EXISTS*/ `maintenance` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci */;

USE `maintenance`;
DROP TABLE IF EXISTS `ticket`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `ticket` (
  `id_ticket` bigint(20) NOT NULL AUTO_INCREMENT,
  `categorie` enum('RESEAU','EQUIPEMENT','ELECTRICITE','PLOMBERIE') DEFAULT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `date_creation` datetime(6) DEFAULT NULL,
  `description` varchar(255) DEFAULT NULL,
  `id_ressource_concernee` bigint(20) DEFAULT NULL,
  `id_technicien_assigne` bigint(20) DEFAULT NULL,
  `id_user_createur` bigint(20) DEFAULT NULL,
  `priorite` enum('FAIBLE','MOYENNE','ELEVEE','URGENTE') DEFAULT NULL,
  `statut` enum('OUVERT','AFFECTE','EN_COURS','RESOLU','CLOTURE','ANNULE') DEFAULT NULL,
  `titre` varchar(255) DEFAULT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  PRIMARY KEY (`id_ticket`)
) ENGINE=InnoDB AUTO_INCREMENT=1006 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

/*!40000 ALTER TABLE `ticket` DISABLE KEYS */;
INSERT INTO `ticket` (`id_ticket`, `categorie`, `created_at`, `date_creation`, `description`, `id_ressource_concernee`, `id_technicien_assigne`, `id_user_createur`, `priorite`, `statut`, `titre`, `updated_at`) VALUES (1,'EQUIPEMENT','2026-12-04 10:57:39.000000','2026-12-04 10:57:39.000000','Reparation du videoprojecteur de la salle B204.',1,2,2,'MOYENNE','RESOLU','Reparation du videoprojecteur de la salle B204.','2026-12-29 23:18:05.894612');
INSERT INTO `ticket` (`id_ticket`, `categorie`, `created_at`, `date_creation`, `description`, `id_ressource_concernee`, `id_technicien_assigne`, `id_user_createur`, `priorite`, `statut`, `titre`, `updated_at`) VALUES (1001,'EQUIPEMENT','2026-10-05 14:20:00.000000','2026-10-05 14:20:00.000000','ESPRIT Tunis - Bloc A, salle A204 (2e etage) : le climatiseur ne refroidit plus correctement.',2001,3,2,'MOYENNE','AFFECTE','le climatiseur ne refroidit plus correctement.','2026-12-21 18:48:29.000000');
INSERT INTO `ticket` (`id_ticket`, `categorie`, `created_at`, `date_creation`, `description`, `id_ressource_concernee`, `id_technicien_assigne`, `id_user_createur`, `priorite`, `statut`, `titre`, `updated_at`) VALUES (1002,'EQUIPEMENT','2026-11-05 12:10:00.000000','2026-11-05 12:10:00.000000','ESPRIT Tunis - Bloc B, salle B105 (1er etage) : le videoprojecteur ne detecte plus le signal HDMI.',2002,3,2,'MOYENNE','RESOLU','le videoprojecteur ne detecte plus le signal HDMI.','2026-12-21 18:50:05.000000');
INSERT INTO `ticket` (`id_ticket`, `categorie`, `created_at`, `date_creation`, `description`, `id_ressource_concernee`, `id_technicien_assigne`, `id_user_createur`, `priorite`, `statut`, `titre`, `updated_at`) VALUES (1003,'ELECTRICITE','2026-11-16 16:35:00.000000','2026-11-16 16:35:00.000000','ESPRIT Tunis - Bloc C, salle C007 (rez-de-chaussee) : deux prises electriques ne fonctionnent plus.',2003,3,4,'MOYENNE','RESOLU','deux prises electriques ne fonctionnent plus.','2026-12-29 17:48:50.000000');
INSERT INTO `ticket` (`id_ticket`, `categorie`, `created_at`, `date_creation`, `description`, `id_ressource_concernee`, `id_technicien_assigne`, `id_user_createur`, `priorite`, `statut`, `titre`, `updated_at`) VALUES (1004,'PLOMBERIE','2026-11-09 09:25:00.000000','2026-11-09 09:25:00.000000','ESPRIT Tunis - Bloc H, salle H301 (3e etage) : fuite sous un lavabo, prise en charge transferee a une autre equipe.',2004,3,4,'MOYENNE','EN_COURS','fuite sous un lavabo, prise en charge transferee a une autre equipe.','2026-12-29 22:20:44.000000');
INSERT INTO `ticket` (`id_ticket`, `categorie`, `created_at`, `date_creation`, `description`, `id_ressource_concernee`, `id_technicien_assigne`, `id_user_createur`, `priorite`, `statut`, `titre`, `updated_at`) VALUES (1005,'RESEAU','2026-11-12 13:45:00.000000','2026-11-12 13:45:00.000000','ESPRIT Tunis - Bloc M, salle M406 (4e etage) : la connexion Ethernet RJ45 est intermittente.',2005,3,2,'MOYENNE','AFFECTE','la connexion Ethernet RJ45 est intermittente.','2026-11-13 15:00:00.000000');
/*!40000 ALTER TABLE `ticket` ENABLE KEYS */;
DROP TABLE IF EXISTS `ticket_commentaire`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `ticket_commentaire` (
  `id_commentaire` bigint(20) NOT NULL AUTO_INCREMENT,
  `contenu` varchar(255) DEFAULT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `id_user_auteur` bigint(20) DEFAULT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  `id_ticket` bigint(20) DEFAULT NULL,
  PRIMARY KEY (`id_commentaire`),
  KEY `FKon8pjjj3bwptemichl2y4i07y` (`id_ticket`),
  CONSTRAINT `FKon8pjjj3bwptemichl2y4i07y` FOREIGN KEY (`id_ticket`) REFERENCES `ticket` (`id_ticket`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

/*!40000 ALTER TABLE `ticket_commentaire` DISABLE KEYS */;
/*!40000 ALTER TABLE `ticket_commentaire` ENABLE KEYS */;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

