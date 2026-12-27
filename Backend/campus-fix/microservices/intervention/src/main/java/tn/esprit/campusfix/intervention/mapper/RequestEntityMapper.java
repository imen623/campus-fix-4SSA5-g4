package tn.esprit.campusfix.intervention.mapper;

import org.springframework.stereotype.Component;
import tn.esprit.campusfix.intervention.domain.Code;
import tn.esprit.campusfix.intervention.domain.Element;
import tn.esprit.campusfix.intervention.domain.ElementInspection;
import tn.esprit.campusfix.intervention.domain.Inspection;
import tn.esprit.campusfix.intervention.domain.Intervention;
import tn.esprit.campusfix.intervention.domain.RapportIntervention;
import tn.esprit.campusfix.intervention.dto.request.CodeRequest;
import tn.esprit.campusfix.intervention.dto.request.ElementInspectionRequest;
import tn.esprit.campusfix.intervention.dto.request.ElementRequest;
import tn.esprit.campusfix.intervention.dto.request.EntityReferenceRequest;
import tn.esprit.campusfix.intervention.dto.request.InspectionRequest;
import tn.esprit.campusfix.intervention.dto.request.InterventionRequest;
import tn.esprit.campusfix.intervention.dto.request.RapportInterventionRequest;

@Component
public class RequestEntityMapper {

    public Code toEntity(CodeRequest request) {
        Code entity = new Code();
        entity.setValeur(request.getValeur());
        entity.setDescription(request.getDescription());
        return entity;
    }

    public Element toEntity(ElementRequest request) {
        Element entity = new Element();
        entity.setDescription(request.getDescription());
        return entity;
    }

    public Inspection toEntity(InspectionRequest request) {
        Inspection entity = new Inspection();
        entity.setDateInspection(request.getDateInspection());
        entity.setDescription(request.getDescription());
        entity.setResultat(request.getResultat());
        entity.setIntervention(toInterventionReference(request.getIntervention()));
        return entity;
    }

    public ElementInspection toEntity(ElementInspectionRequest request) {
        ElementInspection entity = new ElementInspection();
        entity.setValeur(request.getValeur());
        entity.setConformite(request.getConformite());
        entity.setRemarque(request.getRemarque());
        entity.setInspection(toInspectionReference(request.getInspection()));
        entity.setElement(toElementReference(request.getElement()));
        entity.setCode(toCodeReference(request.getCode()));
        return entity;
    }

    public Intervention toEntity(InterventionRequest request) {
        Intervention entity = new Intervention();
        entity.setDatePlanifiee(request.getDatePlanifiee());
        entity.setDateDebut(request.getDateDebut());
        entity.setDateFin(request.getDateFin());
        entity.setStatut(request.getStatut());
        entity.setDescription(request.getDescription());
        entity.setSignalementId(request.getSignalementId());
        entity.setEquipementId(request.getEquipementId());
        entity.setDemandeurId(request.getDemandeurId());
        entity.setTechnicienAffecteId(request.getTechnicienAffecteId());
        return entity;
    }

    public RapportIntervention toEntity(RapportInterventionRequest request) {
        RapportIntervention entity = new RapportIntervention();
        entity.setDateRapport(request.getDateRapport());
        entity.setTravauxEffectues(request.getTravauxEffectues());
        entity.setResultat(request.getResultat());
        entity.setRemarques(request.getRemarques());
        entity.setIntervention(toInterventionReference(request.getIntervention()));
        return entity;
    }

    private Intervention toInterventionReference(EntityReferenceRequest reference) {
        if (reference == null) {
            return null;
        }
        Intervention entity = new Intervention();
        entity.setId(reference.getId());
        return entity;
    }

    private Inspection toInspectionReference(EntityReferenceRequest reference) {
        if (reference == null) {
            return null;
        }
        Inspection entity = new Inspection();
        entity.setId(reference.getId());
        return entity;
    }

    private Element toElementReference(EntityReferenceRequest reference) {
        if (reference == null) {
            return null;
        }
        Element entity = new Element();
        entity.setId(reference.getId());
        return entity;
    }

    private Code toCodeReference(EntityReferenceRequest reference) {
        if (reference == null) {
            return null;
        }
        Code entity = new Code();
        entity.setId(reference.getId());
        return entity;
    }
}
