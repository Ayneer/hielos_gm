package co.hielosgm.usecase.catalog.listmeasurementunits;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.hielosgm.model.catalog.entity.MeasurementUnit;
import co.hielosgm.model.catalog.enums.MeasurementUnitStatus;
import co.hielosgm.model.shared.exception.AccessDeniedException;
import co.hielosgm.usecase.catalog.InMemoryMeasurementUnits;
import co.hielosgm.usecase.organization.RequesterFixtures;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.test.StepVerifier;

/**
 * FR-CAT-004: the administrator reads the units of the organization, active and disabled, by name.
 */
class ListMeasurementUnitsUseCaseTests {

    private static final UUID USER = UUID.fromString("00000000-0000-0000-0000-0000000000b1");
    private static final UUID ORGANIZATION = UUID.fromString("00000000-0000-0000-0000-0000000000c1");

    private final InMemoryMeasurementUnits units = new InMemoryMeasurementUnits();
    private final ListMeasurementUnitsUseCase useCase = new ListMeasurementUnitsUseCase(units);

    @Test
    @DisplayName("FR-CAT-004: the units of the organization are listed by name, with the disabled ones")
    void listsUnitsOfTheOrganization() {
        MeasurementUnit pound = units.add(ORGANIZATION, "libra", "lb", MeasurementUnitStatus.INACTIVE, 0);
        MeasurementUnit kilogram = units.add(ORGANIZATION, "Kilogramo", "kg", MeasurementUnitStatus.ACTIVE, 0);
        units.add(UUID.fromString("00000000-0000-0000-0000-0000000000c2"), "Bolsa", "bl",
                MeasurementUnitStatus.ACTIVE, 0);

        StepVerifier.create(useCase.execute(
                        new ListMeasurementUnitsQuery(RequesterFixtures.administrator(USER, ORGANIZATION))))
                .expectNext(kilogram, pound)
                .verifyComplete();
    }

    @Test
    @DisplayName("FR-CAT-004: any other role is denied, and the query needs its requester")
    void otherRoleIsDenied() {
        units.add(ORGANIZATION, "Kilogramo", "kg", MeasurementUnitStatus.ACTIVE, 0);

        StepVerifier.create(useCase.execute(
                        new ListMeasurementUnitsQuery(RequesterFixtures.seller(USER, ORGANIZATION))))
                .verifyError(AccessDeniedException.class);
        assertThatThrownBy(() -> new ListMeasurementUnitsQuery(null)).isInstanceOf(IllegalArgumentException.class);
    }
}
