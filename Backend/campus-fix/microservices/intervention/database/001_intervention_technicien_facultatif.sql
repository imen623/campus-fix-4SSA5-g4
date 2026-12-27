-- A executer sur la base MySQL du microservice Intervention existante.
-- Les interventions planifiees peuvent attendre une prise en charge.
ALTER TABLE interventions MODIFY COLUMN technicien_affecte_id BIGINT NULL;
