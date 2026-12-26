package tn.esprit.campusfix.greencampus.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.campusfix.greencampus.dto.request.EquipmentProfileRequest;
import tn.esprit.campusfix.greencampus.dto.response.EquipmentProfileResponse;
import tn.esprit.campusfix.greencampus.service.ProfileService;

@RestController
@RequestMapping("/api/profils-equipements")
@RequiredArgsConstructor
@Tag(name = "Profils energetiques", description = "Seuil normal de consommation par categorie et par heure")
public class EquipmentProfileController {
    private final ProfileService service;

    @GetMapping
    @Operation(summary = "Lister les profils energetiques")
    public List<EquipmentProfileResponse> list() {
        return service.list();
    }

    @GetMapping("/{categorie}")
    @Operation(summary = "Consulter le profil d'une categorie")
    public EquipmentProfileResponse get(@PathVariable String categorie) {
        return service.get(categorie);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Creer un profil energetique")
    public EquipmentProfileResponse create(@Valid @RequestBody EquipmentProfileRequest request) {
        return service.create(request);
    }

    @PutMapping("/{categorie}")
    @Operation(summary = "Modifier le seuil d'un profil energetique")
    public EquipmentProfileResponse update(@PathVariable String categorie,
            @Valid @RequestBody EquipmentProfileRequest request) {
        return service.update(categorie, request);
    }

    @DeleteMapping("/{categorie}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un profil sans modifier l'historique")
    public void delete(@PathVariable String categorie) {
        service.delete(categorie);
    }
}
