package tn.esprit.campusfix.greencampus.service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import tn.esprit.campusfix.greencampus.domain.AlertStatus;
import tn.esprit.campusfix.greencampus.domain.EcologicalAlert;
import tn.esprit.campusfix.greencampus.dto.request.TreatAlertRequest;
import tn.esprit.campusfix.greencampus.dto.response.EcologicalAlertResponse;
import tn.esprit.campusfix.greencampus.exception.ApiException;
import tn.esprit.campusfix.greencampus.mapper.GreenCampusMapper;
import tn.esprit.campusfix.greencampus.repository.EcologicalAlertRepository;

@Service
@RequiredArgsConstructor
public class AlertServiceImpl implements AlertService {
    private final EcologicalAlertRepository repository;
    private final GreenCampusMapper mapper;
    private final Clock clock;

    @Override
    public Page<EcologicalAlertResponse> list(LocalDate date, AlertStatus statut, int page, int size) {
        Pageable pageable = PageRequests.create(page, size,
                Sort.by(Sort.Order.desc("date"), Sort.Order.desc("creeLe"), Sort.Order.asc("id")));
        Page<EcologicalAlert> alerts;
        if (date != null && statut != null) {
            alerts = repository.findByDateAndStatut(date, statut, pageable);
        } else if (date != null) {
            alerts = repository.findByDate(date, pageable);
        } else if (statut != null) {
            alerts = repository.findByStatut(statut, pageable);
        } else {
            alerts = repository.findAll(pageable);
        }
        return alerts.map(mapper::toResponse);
    }

    @Override
    public EcologicalAlertResponse traiter(String id, TreatAlertRequest request, String acteur) {
        if (id == null || id.isBlank() || request == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "L'alerte et la requete de traitement sont obligatoires");
        }
        if (acteur == null || acteur.isBlank()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "L'identite du responsable est obligatoire");
        }
        String commentaire = request.commentaire() == null ? null : request.commentaire().trim();
        if (commentaire != null && commentaire.length() > 1000) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Le commentaire ne doit pas depasser 1000 caracteres");
        }
        EcologicalAlert alert = repository.findById(id).orElseThrow(() ->
                new ApiException(HttpStatus.NOT_FOUND, "Alerte ecologique introuvable"));
        if (alert.getStatut() != AlertStatus.OUVERTE) {
            throw new ApiException(HttpStatus.CONFLICT, "Cette alerte a deja ete traitee");
        }
        Instant now = clock.instant();
        // La condition sur le statut empeche deux responsables d'ecraser leur traitement.
        if (repository.traiterSiOuverte(id, commentaire, now, acteur) != 1) {
            throw new ApiException(HttpStatus.CONFLICT, "Cette alerte a deja ete traitee par une autre requete");
        }
        alert.setStatut(AlertStatus.TRAITEE);
        alert.setCommentaire(commentaire);
        alert.setTraiteeLe(now);
        alert.setTraiteePar(acteur);
        return mapper.toResponse(alert);
    }
}
