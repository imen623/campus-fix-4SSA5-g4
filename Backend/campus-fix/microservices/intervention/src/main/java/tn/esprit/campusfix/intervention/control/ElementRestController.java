package tn.esprit.campusfix.intervention.control;

import tn.esprit.campusfix.intervention.domain.Element;
import tn.esprit.campusfix.intervention.dto.request.ElementRequest;
import tn.esprit.campusfix.intervention.mapper.RequestEntityMapper;

import tn.esprit.campusfix.intervention.service.ElementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/elements")
@AllArgsConstructor
@Tag(name = "Gestion Element")
public class ElementRestController {
    private final ElementService service;
    private final RequestEntityMapper requestEntityMapper;

    @Operation(description = "Recuperer tous les elements")
    @GetMapping
    public List<Element> retrieveAll() {
        return service.retrieveAllElements();
    }

    @Operation(description = "Recuperer un Element par son identifiant")
    @GetMapping("/{id}")
    public Element retrieve(@PathVariable Long id) {
        return service.retrieveElement(id);
    }

    @Operation(description = "Ajouter un Element")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Element add(@Valid @RequestBody ElementRequest valeur) {
        return service.addElement(requestEntityMapper.toEntity(valeur));
    }

    @Operation(description = "Modifier un Element")
    @PutMapping("/{id}")
    public Element modify(@PathVariable Long id, @Valid @RequestBody ElementRequest valeur) {
        return service.modifyElement(id, requestEntityMapper.toEntity(valeur));
    }

    @Operation(description = "Supprimer un Element")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable Long id) {
        service.removeElement(id);
    }

}
