package tn.esprit.campusfix.intervention.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TechnicienResponse(Long id, String nom, String prenom, String email) {
}
