package tn.esprit.campusfix.roomresource.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.campusfix.roomresource.dto.RessourceRequestDTO;
import tn.esprit.campusfix.roomresource.dto.RessourceResponseDTO;
import tn.esprit.campusfix.roomresource.entity.Ressource;
import tn.esprit.campusfix.roomresource.enums.RessourceStatus;
import tn.esprit.campusfix.roomresource.enums.RessourceType;
import tn.esprit.campusfix.roomresource.exception.BusinessConflictException;
import tn.esprit.campusfix.roomresource.mapper.RessourceMapper;
import tn.esprit.campusfix.roomresource.exception.InvalidPeriodException;
import tn.esprit.campusfix.roomresource.exception.ResourceNotFoundException;
import tn.esprit.campusfix.roomresource.repository.ReservationRepository;
import tn.esprit.campusfix.roomresource.repository.RessourceRepository;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class RessourceServiceImpl implements RessourceService {

    private final RessourceRepository ressourceRepository;
    private final ReservationRepository reservationRepository;

    @Override
    public RessourceResponseDTO createRessource(RessourceRequestDTO dto) {
        Ressource ressource = Ressource.builder()
                .nom(dto.getNom())
                .type(dto.getType())
                .categorie(dto.getCategorie())
                .description(dto.getDescription())
                .localisation(dto.getLocalisation())
                .capacite(dto.getCapacite())
                .codeInventaire(dto.getCodeInventaire())
                .statut(dto.getStatut() != null ? dto.getStatut() : RessourceStatus.ACTIVE)
                .build();

        Ressource saved = ressourceRepository.save(ressource);
        return RessourceMapper.toResponse(saved);
    }

    @Override
    public RessourceResponseDTO updateRessource(Long id, RessourceRequestDTO dto) {
        Ressource ressource = findEntityById(id);

        RessourceMapper.updateEntity(ressource, dto);

        Ressource updated = ressourceRepository.save(ressource);
        return RessourceMapper.toResponse(updated);
    }

    @Override
    public void deleteRessource(Long id) {
        Ressource ressource = findEntityById(id);
        if (reservationRepository.existsByRessourcesId(id)) {
            throw new BusinessConflictException("Impossible de supprimer : la ressource '" + ressource.getNom()
                    + "' est liee a des reservations. Passez-la plutot a INACTIVE.");
        }
        ressourceRepository.delete(ressource);
    }

    @Override
    @Transactional(readOnly = true)
    public RessourceResponseDTO getRessourceById(Long id) {
        return RessourceMapper.toResponse(findEntityById(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<RessourceResponseDTO> getAllRessources() {
        return ressourceRepository.findAll()
                .stream()
                .map(RessourceMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<RessourceResponseDTO> getRessourcesByStatut(RessourceStatus statut) {
        return ressourceRepository.findByStatut(statut)
                .stream()
                .map(RessourceMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<RessourceResponseDTO> getRessourcesByType(RessourceType type) {
        return ressourceRepository.findByType(type)
                .stream()
                .map(RessourceMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<RessourceResponseDTO> filterRessources(RessourceType type, String categorie, String localisation) {
        return ressourceRepository.findByTypeAndCategorieAndLocalisation(type, categorie, localisation)
                .stream()
                .map(RessourceMapper::toResponse)
                .toList();
    }

    @Override
    public RessourceResponseDTO updateStatut(Long id, RessourceStatus newStatut) {
        Ressource ressource = findEntityById(id);
        ressource.setStatut(newStatut);
        return RessourceMapper.toResponse(ressourceRepository.save(ressource));
    }

    @Override
    @Transactional(readOnly = true)
    public List<RessourceResponseDTO> getAvailableRessources(LocalDateTime debut, LocalDateTime fin) {
        if (debut == null || fin == null || !debut.isBefore(fin)) {
            throw new InvalidPeriodException("La date de debut doit etre anterieure a la date de fin");
        }
        return ressourceRepository.findAvailableRessources(debut, fin)
                .stream()
                .map(RessourceMapper::toResponse)
                .toList();
    }

    private Ressource findEntityById(Long id) {
        return ressourceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ressource introuvable avec l'identifiant : " + id));
    }
}
