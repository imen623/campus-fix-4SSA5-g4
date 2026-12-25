package tn.esprit.campusfix.event.client;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.esprit.campusfix.event.client.dto.ClubDTO;
import tn.esprit.campusfix.event.entity.Club;
import tn.esprit.campusfix.event.exception.BadRequestException;
import tn.esprit.campusfix.event.repository.ClubRepository;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tests unitaires pour ClubServiceValidator (validation locale via ClubRepository).
 */
@ExtendWith(MockitoExtension.class)
class ClubServiceValidatorTest {

    @Mock
    private ClubRepository clubRepository;

    @InjectMocks
    private ClubServiceValidator clubServiceValidator;

    @Test
    @DisplayName("Doit retourner le ClubDTO si le club existe dans la base locale")
    void validerClubExiste_ClubExistant_RetourneClubDTO() {
        Club club = new Club("Club Robotique", "Description robotique");
        when(clubRepository.findById(1L)).thenReturn(Optional.of(club));

        ClubDTO result = clubServiceValidator.validerClubExiste(1L);

        assertNotNull(result);
        assertEquals("Club Robotique", result.getNom());
        assertEquals("Description robotique", result.getDescription());
        verify(clubRepository).findById(1L);
    }

    @Test
    @DisplayName("Doit lever BadRequestException (400) si le club n'existe pas dans la base locale")
    void validerClubExiste_ClubInexistant_DoitLeverBadRequestException() {
        when(clubRepository.findById(99L)).thenReturn(Optional.empty());

        BadRequestException exception = assertThrows(BadRequestException.class,
                () -> clubServiceValidator.validerClubExiste(99L));

        assertEquals("Le club spécifié avec l'identifiant 99 n'existe pas.", exception.getMessage());
        verify(clubRepository).findById(99L);
    }

    @Test
    @DisplayName("Doit lever BadRequestException (400) si clubId est nul")
    void validerClubExiste_ClubIdNull_DoitLeverBadRequestException() {
        assertThrows(BadRequestException.class, () -> clubServiceValidator.validerClubExiste(null));
        verify(clubRepository, never()).findById(null);
    }
}
