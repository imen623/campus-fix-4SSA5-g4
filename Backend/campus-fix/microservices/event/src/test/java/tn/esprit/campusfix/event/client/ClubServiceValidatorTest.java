package tn.esprit.campusfix.event.client;

import feign.FeignException;
import feign.Request;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.esprit.campusfix.event.client.dto.ClubDTO;
import tn.esprit.campusfix.event.exception.BadRequestException;
import tn.esprit.campusfix.event.exception.ServiceUnavailableException;

import java.nio.charset.StandardCharsets;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tests unitaires pour ClubServiceValidator (gestion 400/503 et mode dev).
 */
@ExtendWith(MockitoExtension.class)
class ClubServiceValidatorTest {

    @Mock
    private ClubClient clubClient;

    @Test
    @DisplayName("Doit ignorer l'appel Feign quand clubValidationEnabled=false (profil dev)")
    void validerClubExiste_ModeDevDesactive_RetourneClubFactice() {
        ClubServiceValidator validator = new ClubServiceValidator(clubClient, false);

        ClubDTO result = validator.validerClubExiste(1L);

        assertNotNull(result);
        assertEquals(1L, result.getId());
        verify(clubClient, never()).getClubById(1L);
    }

    @Test
    @DisplayName("Doit lever BadRequestException (400) si le Club Service retourne 404")
    void validerClubExiste_ClubIntrouvable_DoitLeverBadRequestException() {
        ClubServiceValidator validator = new ClubServiceValidator(clubClient, true);
        Request dummyRequest = Request.create(Request.HttpMethod.GET, "/api/clubs/99",
                Collections.emptyMap(), null, StandardCharsets.UTF_8, null);
        when(clubClient.getClubById(99L))
                .thenThrow(new FeignException.NotFound("Not Found", dummyRequest, null, null));

        assertThrows(BadRequestException.class, () -> validator.validerClubExiste(99L));
    }

    @Test
    @DisplayName("Doit lever ServiceUnavailableException (503) si le Club Service est indisponible")
    void validerClubExiste_ServiceIndisponible_DoitLeverServiceUnavailableException() {
        ClubServiceValidator validator = new ClubServiceValidator(clubClient, true);
        Request dummyRequest = Request.create(Request.HttpMethod.GET, "/api/clubs/1",
                Collections.emptyMap(), null, StandardCharsets.UTF_8, null);
        when(clubClient.getClubById(1L))
                .thenThrow(new FeignException.ServiceUnavailable("Service Unavailable", dummyRequest, null, null));

        assertThrows(ServiceUnavailableException.class, () -> validator.validerClubExiste(1L));
    }
}
