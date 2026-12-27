package tn.esprit.campusfix.greencampus.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record RemoteResource(Long id, String nom, String type, String categorie) {
}
