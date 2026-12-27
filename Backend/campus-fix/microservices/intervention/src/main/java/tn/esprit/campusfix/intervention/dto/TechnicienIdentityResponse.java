package tn.esprit.campusfix.intervention.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TechnicienIdentityResponse(Long id, String keycloakId, String role, String statut) {
}
