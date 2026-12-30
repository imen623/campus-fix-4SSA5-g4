-- Ajouter le suivi du createur pour les nouvelles interventions.
-- Les anciennes lignes restent sans auteur : le technicien affecte ne prouve
-- pas qui les a creees. Le backend renseigne cette valeur depuis le JWT.
ALTER TABLE interventions
    ADD COLUMN createur_keycloak_id VARCHAR(255) DEFAULT NULL;
