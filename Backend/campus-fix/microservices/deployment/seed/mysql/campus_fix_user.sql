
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

CREATE DATABASE /*!32312 IF NOT EXISTS*/ `campus_fix_user` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci */;

USE `campus_fix_user`;
DROP TABLE IF EXISTS `profils`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `profils` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `departement` varchar(100) DEFAULT NULL,
  `niveau` varchar(50) DEFAULT NULL,
  `numero_etudiant` varchar(100) DEFAULT NULL,
  `telephone` varchar(30) DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

/*!40000 ALTER TABLE `profils` DISABLE KEYS */;
/*!40000 ALTER TABLE `profils` ENABLE KEYS */;
DROP TABLE IF EXISTS `utilisateurs`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `utilisateurs` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `email` varchar(254) NOT NULL,
  `keycloak_id` varchar(255) DEFAULT NULL,
  `nom` varchar(100) NOT NULL,
  `prenom` varchar(100) NOT NULL,
  `role` enum('ADMIN','ETUDIANT','GESTIONNAIRE_OBJETS_TROUVES','GESTIONNAIRE_PARKING','RESPONSABLE_EVENEMENT','RESPONSABLE_MAINTENANCE','TECHNICIEN') NOT NULL,
  `statut` enum('ACTIF','INACTIF','SUSPENDU') NOT NULL,
  `username` varchar(100) NOT NULL,
  `profil_id` bigint(20) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK6ldvumu3hqvnmmxy1b6lsxwqy` (`email`),
  UNIQUE KEY `UKl8ivthvih63lgxwa4uqwmbqj9` (`username`),
  UNIQUE KEY `UKh75wqhch7ggn6tpprlmj6dxbn` (`keycloak_id`),
  UNIQUE KEY `UKookfxkx9gmd3xtkvon0gmjq0f` (`profil_id`),
  CONSTRAINT `FKw4k32csoels2hph7whfccjue` FOREIGN KEY (`profil_id`) REFERENCES `profils` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=10 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

/*!40000 ALTER TABLE `utilisateurs` DISABLE KEYS */;
INSERT INTO `utilisateurs` (`id`, `email`, `keycloak_id`, `nom`, `prenom`, `role`, `statut`, `username`, `profil_id`) VALUES (2,'mohamed@gmail.com','5be408a2-6de3-4f6c-8d15-be410c6b6cf5','Jbeli','Mohamed','TECHNICIEN','ACTIF','mohamed',NULL);
INSERT INTO `utilisateurs` (`id`, `email`, `keycloak_id`, `nom`, `prenom`, `role`, `statut`, `username`, `profil_id`) VALUES (3,'ahmed@gmail.com','cca2ffce-0fe9-4460-b2c0-e2936b888a80','Refai','Ahmed','TECHNICIEN','ACTIF','ahmed',NULL);
INSERT INTO `utilisateurs` (`id`, `email`, `keycloak_id`, `nom`, `prenom`, `role`, `statut`, `username`, `profil_id`) VALUES (4,'ali@gmail.com','998b0c7e-0c1b-4bab-8263-d8bf5195c462','Hassen','Ali','ETUDIANT','ACTIF','ali',NULL);
INSERT INTO `utilisateurs` (`id`, `email`, `keycloak_id`, `nom`, `prenom`, `role`, `statut`, `username`, `profil_id`) VALUES (5,'admin-campus@campus-fix.test','21523531-8329-48ab-871b-cb4aa921e0ca','Campus','Admin','ADMIN','ACTIF','admin-campus',NULL);
INSERT INTO `utilisateurs` (`id`, `email`, `keycloak_id`, `nom`, `prenom`, `role`, `statut`, `username`, `profil_id`) VALUES (6,'responsable-maintenance@campus-fix.test','2b72d4c2-2964-4c44-ad5d-903f60e78d1d','Maintenance','Responsable','RESPONSABLE_MAINTENANCE','ACTIF','responsable-maintenance',NULL);
INSERT INTO `utilisateurs` (`id`, `email`, `keycloak_id`, `nom`, `prenom`, `role`, `statut`, `username`, `profil_id`) VALUES (7,'responsable-evenement@campus-fix.test','29435e7e-678d-4780-be2d-ff2ec0efcde7','Evenement','Responsable','RESPONSABLE_EVENEMENT','ACTIF','responsable-evenement',NULL);
INSERT INTO `utilisateurs` (`id`, `email`, `keycloak_id`, `nom`, `prenom`, `role`, `statut`, `username`, `profil_id`) VALUES (8,'gestionnaire-parking@campus-fix.test','9f7d8e9e-ed90-4394-a40c-0f98e21ba66b','Parking','Gestionnaire','GESTIONNAIRE_PARKING','ACTIF','gestionnaire-parking',NULL);
INSERT INTO `utilisateurs` (`id`, `email`, `keycloak_id`, `nom`, `prenom`, `role`, `statut`, `username`, `profil_id`) VALUES (9,'gestionnaire-objets@campus-fix.test','04680d08-b83a-4b57-abdf-1766cb003b2c','Objets','Gestionnaire','GESTIONNAIRE_OBJETS_TROUVES','ACTIF','gestionnaire-objets',NULL);
/*!40000 ALTER TABLE `utilisateurs` ENABLE KEYS */;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

