-- Reconciliation des donnees locales autorisee par le proprietaire du projet.
-- Sauvegarder maintenance et campusfix_intervention avant execution.
-- Remplace les tickets Maintenance a partir des signalement_id existants.
-- Corrections Intervention autorisees : suppression de la ligne de demonstration
-- #6 (identifiants a zero), demandeur de l'intervention #7 : 1 -> 2.
-- Executer en mode batch, sans --force : une erreur annule la transaction.

SET NAMES utf8mb4;
USE maintenance;

CREATE TEMPORARY TABLE maintenance_sync_guard (
    valid TINYINT NOT NULL CHECK (valid = 1)
) ENGINE = InnoDB;

START TRANSACTION;

-- Verrouiller les donnees sources et les tickets pendant le remplacement.
SELECT id FROM campusfix_intervention.interventions ORDER BY id FOR UPDATE;
SELECT id_ticket FROM ticket ORDER BY id_ticket FOR UPDATE;

DELETE FROM campusfix_intervention.interventions
WHERE id = 6
  AND signalement_id = 0
  AND equipement_id = 0
  AND demandeur_id = 0
  AND technicien_affecte_id = 0
  AND NOT EXISTS (
      SELECT 1 FROM campusfix_intervention.inspections WHERE intervention_id = 6
  )
  AND NOT EXISTS (
      SELECT 1 FROM campusfix_intervention.rapports_intervention WHERE intervention_id = 6
  );

UPDATE campusfix_intervention.interventions
SET demandeur_id = 2, date_miseajour = CURRENT_TIMESTAMP(6)
WHERE id = 7 AND signalement_id = 1 AND demandeur_id = 1;

-- Refuser les identifiants invalides, les utilisateurs absents et les sources
-- incompatibles pour un meme ticket. Aucune autre base n'est modifiee.
INSERT INTO maintenance_sync_guard (valid)
SELECT CASE WHEN
    EXISTS (SELECT 1 FROM campusfix_intervention.interventions)
    AND NOT EXISTS (
        SELECT 1
        FROM campusfix_intervention.interventions i
        LEFT JOIN campus_fix_user.utilisateurs demandeur ON demandeur.id = i.demandeur_id
        LEFT JOIN campus_fix_user.utilisateurs technicien ON technicien.id = i.technicien_affecte_id
        WHERE i.signalement_id <= 0
           OR i.equipement_id <= 0
           OR i.demandeur_id <= 0
           OR demandeur.id IS NULL
           OR CHAR_LENGTH(i.description) > 255
           OR (i.technicien_affecte_id IS NOT NULL AND (
               i.technicien_affecte_id <= 0
               OR technicien.id IS NULL
               OR technicien.role <> 'TECHNICIEN'
               OR technicien.statut <> 'ACTIF'
           ))
    )
    AND NOT EXISTS (
        SELECT signalement_id
        FROM campusfix_intervention.interventions
        GROUP BY signalement_id
        HAVING COUNT(DISTINCT demandeur_id) > 1 OR COUNT(DISTINCT equipement_id) > 1
    )
THEN 1 ELSE 0 END;

DELETE FROM ticket_commentaire;
DELETE FROM ticket;

INSERT INTO ticket (
    id_ticket, titre, description, categorie, priorite, statut,
    id_user_createur, id_technicien_assigne, id_ressource_concernee,
    date_creation, created_at, updated_at
)
SELECT
    source.signalement_id,
    LEFT(TRIM(SUBSTRING_INDEX(source.description, ' : ', -1)), 120),
    source.description,
    CASE
        WHEN LOWER(source.description) LIKE '%ethernet%'
          OR LOWER(source.description) LIKE '%rj45%' THEN 'RESEAU'
        WHEN LOWER(source.description) LIKE '%fuite%'
          OR LOWER(source.description) LIKE '%lavabo%' THEN 'PLOMBERIE'
        WHEN LOWER(source.description) LIKE '%electri%'
          OR LOWER(source.description) LIKE '%prises%' THEN 'ELECTRICITE'
        ELSE 'EQUIPEMENT'
    END,
    'MOYENNE',
    CASE source.statut
        WHEN 'EN_COURS' THEN 'EN_COURS'
        WHEN 'TERMINEE' THEN 'RESOLU'
        -- Une intervention annulee laisse le ticket a replanifier, comme le
        -- consommateur RabbitMQ Maintenance : AFFECTE ou OUVERT.
        ELSE CASE WHEN source.technicien_affecte_id IS NULL THEN 'OUVERT' ELSE 'AFFECTE' END
    END,
    source.demandeur_id,
    source.technicien_affecte_id,
    source.equipement_id,
    source.premier_signalement,
    source.premier_signalement,
    COALESCE(source.date_miseajour, source.date_fin, source.date_debut, source.date_creation, source.date_planifiee)
FROM (
    SELECT i.*,
        MIN(COALESCE(i.date_creation, i.date_planifiee)) OVER (
            PARTITION BY i.signalement_id
        ) AS premier_signalement,
        ROW_NUMBER() OVER (
            PARTITION BY i.signalement_id
            ORDER BY COALESCE(i.date_miseajour, i.date_creation, i.date_planifiee) DESC, i.id DESC
        ) AS rang
    FROM campusfix_intervention.interventions i
) source
WHERE source.rang = 1;

-- Verifier les liens enregistres avant de valider la transaction.
INSERT INTO maintenance_sync_guard (valid)
SELECT CASE WHEN
    (SELECT COUNT(*) FROM ticket) = (
        SELECT COUNT(DISTINCT signalement_id) FROM campusfix_intervention.interventions
    )
    AND NOT EXISTS (
        SELECT 1
        FROM campusfix_intervention.interventions i
        LEFT JOIN ticket t ON t.id_ticket = i.signalement_id
        WHERE t.id_ticket IS NULL
           OR NOT (t.id_user_createur <=> i.demandeur_id)
           OR NOT (t.id_ressource_concernee <=> i.equipement_id)
    )
THEN 1 ELSE 0 END;

COMMIT;
DROP TEMPORARY TABLE maintenance_sync_guard;

SELECT i.id AS intervention_id, CONCAT('TKT-', t.id_ticket) AS ticket,
       t.statut AS statut_ticket, i.statut AS statut_intervention,
       t.id_user_createur, t.id_technicien_assigne, t.id_ressource_concernee
FROM campusfix_intervention.interventions i
JOIN ticket t ON t.id_ticket = i.signalement_id
ORDER BY t.id_ticket;
