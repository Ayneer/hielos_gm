package co.hielosgm.usecase.catalog.reservemeasurementunit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.hielosgm.model.catalog.entity.MeasurementUnit;
import co.hielosgm.model.catalog.enums.MeasurementUnitStatus;
import co.hielosgm.model.shared.exception.AccessDeniedException;
import co.hielosgm.model.shared.value.RequesterValue;
import co.hielosgm.usecase.catalog.InMemoryMeasurementUnits;
import co.hielosgm.usecase.organization.RequesterFixtures;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.test.StepVerifier;

/**
 * FR-CAT-004: a record of another module that is going to use a unit reserves it, so it is not deleted
 * while that record is saved. The caller decides what a disabled unit means for it.
 */
class ReserveMeasurementUnitUseCaseTests {

    private static final UUID USER = UUID.fromString("00000000-0000-0000-0000-0000000000b1");
    private static final UUID ORGANIZATION = UUID.fromString("00000000-0000-0000-0000-0000000000c1");
    private static final RequesterValue ADMINISTRATOR = RequesterFixtures.administrator(USER, ORGANIZATION);

    private final InMemoryMeasurementUnits units = new InMemoryMeasurementUnits();
    private final ReserveMeasurementUnitUseCase useCase = new ReserveMeasurementUnitUseCase(units);

    @Test
    @DisplayName("FR-CAT-004: a unit of the organization, active or disabled, is reserved and returned")
    void reservesUnit() {
        MeasurementUnit pound = units.add(ORGANIZATION, "Libra", "lb", MeasurementUnitStatus.INACTIVE, 0);

        StepVerifier.create(useCase.execute(new ReserveMeasurementUnitQuery(ADMINISTRATOR, pound.id())))
                .expectNext(pound)
                .verifyComplete();
        assertThat(units.lockedToAssign).containsExactly(pound.id());
    }

    @Test
    @DisplayName("FR-CAT-004: a unit of another organization or that does not exist gives nothing")
    void foreignOrMissingGivesNothing() {
        MeasurementUnit foreign = units.add(UUID.fromString("00000000-0000-0000-0000-0000000000c2"), "Libra", "lb",
                MeasurementUnitStatus.ACTIVE, 0);

        StepVerifier.create(useCase.execute(new ReserveMeasurementUnitQuery(ADMINISTRATOR, foreign.id())))
                .verifyComplete();
        StepVerifier.create(useCase.execute(new ReserveMeasurementUnitQuery(ADMINISTRATOR, UUID.randomUUID())))
                .verifyComplete();
        assertThat(units.lockedToAssign).isEmpty();
    }

    @Test
    @DisplayName("FR-CAT-004: any other role is denied, and the query needs its requester and its unit")
    void deniedOrIncomplete() {
        MeasurementUnit kilogram = units.add(ORGANIZATION, "Kilogramo", "kg", MeasurementUnitStatus.ACTIVE, 0);

        StepVerifier.create(useCase.execute(
                        new ReserveMeasurementUnitQuery(RequesterFixtures.seller(USER, ORGANIZATION), kilogram.id())))
                .verifyError(AccessDeniedException.class);
        assertThatThrownBy(() -> new ReserveMeasurementUnitQuery(null, kilogram.id()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ReserveMeasurementUnitQuery(ADMINISTRATOR, null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
