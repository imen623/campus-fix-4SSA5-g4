package tn.esprit.campusfix.trainingworkshop.control;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tn.esprit.campusfix.trainingworkshop.dto.FormationRequest;
import tn.esprit.campusfix.trainingworkshop.dto.FormationResponse;
import tn.esprit.campusfix.trainingworkshop.entities.CategorieFormation;
import tn.esprit.campusfix.trainingworkshop.entities.NiveauFormation;
import tn.esprit.campusfix.trainingworkshop.entities.StatutFormation;
import tn.esprit.campusfix.trainingworkshop.service.IFormationService;

@RestController
@RequestMapping("/api/formations")
@RequiredArgsConstructor
@Tag(name = "Formations", description = "CRUD des formations avec filtres et pagination")
public class FormationRestController {

    private final IFormationService formationService;

    @PostMapping
    @Operation(summary = "Creer une formation")
    @ApiResponse(responseCode = "201", description = "Formation creee")
    @ApiResponse(responseCode = "400", description = "Donnees invalides")
    public ResponseEntity<FormationResponse> createFormation(@Valid @RequestBody FormationRequest request) {
        FormationResponse created = formationService.createFormation(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.getId())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    @Operation(summary = "Lister les formations (filtres categorie, niveau, statut + pagination)")
    @ApiResponse(responseCode = "200", description = "Liste paginee des formations")
    public Page<FormationResponse> getFormations(
            @RequestParam(required = false) CategorieFormation categorie,
            @RequestParam(required = false) NiveauFormation niveau,
            @RequestParam(required = false) StatutFormation statut,
            @ParameterObject @PageableDefault(size = 10, sort = "id") Pageable pageable) {
        return formationService.getFormations(categorie, niveau, statut, pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter une formation par id")
    @ApiResponse(responseCode = "200", description = "Formation trouvee")
    @ApiResponse(responseCode = "404", description = "Formation introuvable")
    public FormationResponse getFormationById(@PathVariable Long id) {
        return formationService.getFormationById(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier une formation")
    @ApiResponse(responseCode = "200", description = "Formation modifiee")
    @ApiResponse(responseCode = "400", description = "Donnees invalides")
    @ApiResponse(responseCode = "404", description = "Formation introuvable")
    public FormationResponse updateFormation(
            @PathVariable Long id,
            @Valid @RequestBody FormationRequest request) {
        return formationService.updateFormation(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer une formation (refuse si des sessions existent)")
    @ApiResponse(responseCode = "204", description = "Formation supprimee")
    @ApiResponse(responseCode = "404", description = "Formation introuvable")
    @ApiResponse(responseCode = "409", description = "Formation liee a des sessions existantes")
    public void deleteFormation(@PathVariable Long id) {
        formationService.deleteFormation(id);
    }
}
