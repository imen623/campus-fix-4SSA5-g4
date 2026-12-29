package tn.esprit.campusfix.roomresource.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.esprit.campusfix.roomresource.dto.RessourceRequestDTO;
import tn.esprit.campusfix.roomresource.dto.RessourceResponseDTO;
import tn.esprit.campusfix.roomresource.entity.Ressource;
import tn.esprit.campusfix.roomresource.enums.RessourceStatus;
import tn.esprit.campusfix.roomresource.enums.RessourceType;
import tn.esprit.campusfix.roomresource.exception.InvalidPeriodException;
import tn.esprit.campusfix.roomresource.exception.ResourceNotFoundException;
import tn.esprit.campusfix.roomresource.repository.RessourceRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RessourceServiceImplTest {

    @Mock
    private RessourceRepository ressourceRepository;

    @Mock
    private tn.esprit.campusfix.roomresource.repository.ReservationRepository reservationRepository;

    private RessourceServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new RessourceServiceImpl(ressourceRepository, reservationRepository);
    }

    @Test
    void createRessource_setsActiveStatusByDefault() {
        RessourceRequestDTO request = RessourceRequestDTO.builder()
                .nom("Salle B102")
                .type(RessourceType.SALLE)
                .categorie("Cours")
                .localisation("Bloc B")
                .capacite(40)
                .build();

        when(ressourceRepository.save(any(Ressource.class))).thenAnswer(inv -> {
            Ressource r = inv.getArgument(0);
            r.setId(1L);
            return r;
        });

        RessourceResponseDTO response = service.createRessource(request);

        assertEquals(1L, response.getId());
        assertEquals("Salle B102", response.getNom());
        assertEquals(RessourceStatus.ACTIVE, response.getStatut());
    }

    @Test
    void getRessourceById_throwsWhenNotFound() {
        when(ressourceRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.getRessourceById(99L));
    }

    @Test
    void updateStatut_updatesAndReturnsNewStatus() {
        Ressource entity = Ressource.builder()
                .id(2L)
                .nom("Projecteur 1")
                .type(RessourceType.EQUIPEMENT)
                .categorie("Audiovisuel")
                .localisation("Magasin")
                .statut(RessourceStatus.ACTIVE)
                .build();

        when(ressourceRepository.findById(2L)).thenReturn(Optional.of(entity));
        when(ressourceRepository.save(any(Ressource.class))).thenAnswer(inv -> inv.getArgument(0));

        RessourceResponseDTO response = service.updateStatut(2L, RessourceStatus.EN_MAINTENANCE);

        assertEquals(RessourceStatus.EN_MAINTENANCE, response.getStatut());
    }

    @Test
    void getAvailableRessources_rejectsInvalidPeriod() {
        LocalDateTime debut = LocalDateTime.of(2027, 6, 10, 14, 0);
        LocalDateTime fin = LocalDateTime.of(2027, 6, 10, 12, 0);

        assertThrows(InvalidPeriodException.class, () -> service.getAvailableRessources(debut, fin));
        verifyNoInteractions(ressourceRepository);
    }

    @Test
    void getAvailableRessources_returnsRepositoryResults() {
        LocalDateTime debut = LocalDateTime.of(2027, 6, 10, 9, 0);
        LocalDateTime fin = LocalDateTime.of(2027, 6, 10, 11, 0);
        Ressource freeRoom = Ressource.builder()
                .id(5L)
                .nom("Amphi A")
                .type(RessourceType.SALLE)
                .categorie("Amphi")
                .localisation("Bloc A")
                .capacite(200)
                .statut(RessourceStatus.ACTIVE)
                .build();

        when(ressourceRepository.findAvailableRessources(debut, fin)).thenReturn(List.of(freeRoom));

        List<RessourceResponseDTO> result = service.getAvailableRessources(debut, fin);

        assertEquals(1, result.size());
        assertEquals("Amphi A", result.get(0).getNom());
    }
}
