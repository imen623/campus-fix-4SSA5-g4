package tn.esprit.campusfix.roomresource.mapper;

import tn.esprit.campusfix.roomresource.dto.RessourceRequestDTO;
import tn.esprit.campusfix.roomresource.dto.RessourceResponseDTO;
import tn.esprit.campusfix.roomresource.entity.Ressource;

public final class RessourceMapper {

    private RessourceMapper() {
    }

    public static void updateEntity(Ressource ressource, RessourceRequestDTO dto) {
        ressource.setNom(dto.getNom());
        ressource.setType(dto.getType());
        ressource.setCategorie(dto.getCategorie());
        ressource.setDescription(dto.getDescription());
        ressource.setLocalisation(dto.getLocalisation());
        ressource.setCapacite(dto.getCapacite());
        ressource.setCodeInventaire(dto.getCodeInventaire());
        if (dto.getStatut() != null) {
            ressource.setStatut(dto.getStatut());
        }
    }

    public static RessourceResponseDTO toResponse(Ressource entity) {
        return RessourceResponseDTO.builder()
                .id(entity.getId())
                .nom(entity.getNom())
                .type(entity.getType())
                .categorie(entity.getCategorie())
                .description(entity.getDescription())
                .localisation(entity.getLocalisation())
                .capacite(entity.getCapacite())
                .codeInventaire(entity.getCodeInventaire())
                .statut(entity.getStatut())
                .build();
    }
}
