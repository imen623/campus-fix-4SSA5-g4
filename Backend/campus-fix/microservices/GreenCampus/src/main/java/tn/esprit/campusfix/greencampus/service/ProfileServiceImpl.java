package tn.esprit.campusfix.greencampus.service;

import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import tn.esprit.campusfix.greencampus.domain.EquipmentProfile;
import tn.esprit.campusfix.greencampus.dto.request.EquipmentProfileRequest;
import tn.esprit.campusfix.greencampus.dto.response.EquipmentProfileResponse;
import tn.esprit.campusfix.greencampus.exception.ApiException;
import tn.esprit.campusfix.greencampus.mapper.GreenCampusMapper;
import tn.esprit.campusfix.greencampus.repository.EquipmentProfileRepository;

@Service
@RequiredArgsConstructor
public class ProfileServiceImpl implements ProfileService {
    private final EquipmentProfileRepository repository;
    private final GreenCampusMapper mapper;

    @Override
    public List<EquipmentProfileResponse> list() {
        return repository.findAll(Sort.by("id").ascending()).stream().map(mapper::toResponse).toList();
    }

    @Override
    public EquipmentProfileResponse get(String categorie) {
        return mapper.toResponse(find(normalize(categorie)));
    }

    @Override
    public EquipmentProfileResponse create(EquipmentProfileRequest request) {
        validateRequest(request);
        String categorie = normalize(request.categorie());
        EquipmentProfile profile = EquipmentProfile.builder().id(categorie).categorie(categorie)
                .seuilNormalKwhParHeure(request.seuilNormalKwhParHeure()).build();
        try {
            return mapper.toResponse(repository.insert(profile));
        } catch (DuplicateKeyException exception) {
            throw new ApiException(HttpStatus.CONFLICT, "Un profil existe deja pour cette categorie");
        }
    }

    @Override
    public EquipmentProfileResponse update(String categorie, EquipmentProfileRequest request) {
        validateRequest(request);
        String id = normalize(categorie);
        if (!id.equals(normalize(request.categorie()))) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La categorie du profil ne peut pas etre renommee");
        }
        EquipmentProfile profile = find(id);
        profile.setSeuilNormalKwhParHeure(request.seuilNormalKwhParHeure());
        return mapper.toResponse(repository.save(profile));
    }

    @Override
    public void delete(String categorie) {
        repository.delete(find(normalize(categorie)));
    }

    private EquipmentProfile find(String id) {
        return repository.findById(id).orElseThrow(() ->
                new ApiException(HttpStatus.NOT_FOUND, "Profil d'equipement introuvable"));
    }

    private String normalize(String categorie) {
        String normalized = categorie == null ? "" : categorie.trim().toUpperCase(Locale.ROOT);
        if (normalized.isBlank() || normalized.length() > 100
                || normalized.chars().anyMatch(Character::isISOControl)) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "La categorie normalisee doit comporter entre 1 et 100 caracteres sans caractere de controle");
        }
        return normalized;
    }

    private void validateRequest(EquipmentProfileRequest request) {
        if (request == null || request.seuilNormalKwhParHeure() == null
                || request.seuilNormalKwhParHeure().signum() <= 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Le seuil normal doit etre strictement positif");
        }
    }
}
