package tn.esprit.campusfix.greencampus.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import tn.esprit.campusfix.greencampus.domain.EquipmentProfile;
import tn.esprit.campusfix.greencampus.dto.request.EquipmentProfileRequest;
import tn.esprit.campusfix.greencampus.exception.ApiException;
import tn.esprit.campusfix.greencampus.mapper.GreenCampusMapper;
import tn.esprit.campusfix.greencampus.repository.EquipmentProfileRepository;

class ProfileServiceTests {
    private final EquipmentProfileRepository repository = mock(EquipmentProfileRepository.class);
    private final ProfileService service = new ProfileServiceImpl(repository, new GreenCampusMapper());

    @Test
    void equivalentCategoryNamesShareOneStableIdentifier() {
        when(repository.insert(any(EquipmentProfile.class))).thenAnswer(call -> call.getArgument(0));

        var response = service.create(new EquipmentProfileRequest("  informatique  ", new BigDecimal("0.15")));

        assertThat(response.id()).isEqualTo("INFORMATIQUE");
        assertThat(response.categorie()).isEqualTo("INFORMATIQUE");
        var saved = ArgumentCaptor.forClass(EquipmentProfile.class);
        verify(repository).insert(saved.capture());
        assertThat(saved.getValue().getSeuilNormalKwhParHeure()).isEqualByComparingTo("0.15");
    }

    @Test
    void concurrentOrRepeatedCreationReturnsConflict() {
        when(repository.insert(any(EquipmentProfile.class))).thenThrow(new DuplicateKeyException("duplicate"));

        assertThatThrownBy(() -> service.create(new EquipmentProfileRequest("PC", BigDecimal.ONE)))
                .isInstanceOfSatisfying(ApiException.class,
                        error -> assertThat(error.getStatus()).isEqualTo(HttpStatus.CONFLICT));
    }

    @ParameterizedTest
    @ValueSource(strings = {"A\nB", "A\tB", " \t\n "})
    void invalidCategoriesAreRejectedBeforePersistence(String categorie) {
        assertThatThrownBy(() -> service.create(new EquipmentProfileRequest(categorie, BigDecimal.ONE)))
                .isInstanceOfSatisfying(ApiException.class,
                        error -> assertThat(error.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
        verifyNoInteractions(repository);
    }

    @Test
    void uppercaseExpansionCannotExceedTheCategoryLimit() {
        String categorie = "\u00DF".repeat(60);

        assertThatThrownBy(() -> service.create(new EquipmentProfileRequest(categorie, BigDecimal.ONE)))
                .isInstanceOfSatisfying(ApiException.class,
                        error -> assertThat(error.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
        verifyNoInteractions(repository);
    }

    @Test
    void profileCannotBeRenamedThroughAnUpdate() {
        assertThatThrownBy(() -> service.update("PC", new EquipmentProfileRequest("CLIMATISATION", BigDecimal.ONE)))
                .isInstanceOfSatisfying(ApiException.class,
                        error -> assertThat(error.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
        verifyNoInteractions(repository);
    }

    @Test
    void thresholdChangePreservesTheNormalizedIdentifier() {
        EquipmentProfile stored = EquipmentProfile.builder().id("PC").categorie("PC")
                .seuilNormalKwhParHeure(new BigDecimal("0.10")).build();
        when(repository.findById("PC")).thenReturn(Optional.of(stored));
        when(repository.save(any(EquipmentProfile.class))).thenAnswer(call -> call.getArgument(0));

        var response = service.update(" pc ", new EquipmentProfileRequest("pC", new BigDecimal("0.20")));

        assertThat(response.id()).isEqualTo("PC");
        assertThat(response.seuilNormalKwhParHeure()).isEqualByComparingTo("0.20");
    }
}
