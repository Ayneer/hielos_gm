package co.hielosgm.usecase.catalog.findmeasurementunit;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.hielosgm.model.catalog.entity.MeasurementUnit;
import co.hielosgm.model.catalog.enums.MeasurementUnitStatus;
import co.hielosgm.model.catalog.exception.MeasurementUnitNotFoundException;
import co.hielosgm.model.shared.exception.AccessDeniedException;
import co.hielosgm.model.shared.value.RequesterValue;
import co.hielosgm.usecase.catalog.InMemoryMeasurementUnits;
import co.hielosgm.usecase.organization.RequesterFixtures;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.test.StepVerifier;

/**
 * FR-CAT-004: the administrator reads one unit of the organization; one of another organization does
 * not exist.
 */
class FindMeasurementUnitUseCaseTests {

    private static final UUID USER = UUID.fromString("00000000-0000-0000-0000-0000000000b1");
    private static final UUID ORGANIZATION = UUID.fromString("00000000-0000-0000-0000-0000000000c1");
    private static final RequesterValue ADMINISTRATOR = RequesterFixtures.administrator(USER, ORGANIZATION);

    private final InMemoryMeasurementUnits units = new InMemoryMeasurementUnits();
    private final FindMeasurementUnitUseCase useCase = new FindMeasurementUnitUseCase(units);

    @Test
    @DisplayName("FR-CAT-004: the administrator reads a unit of the organization, even a disabled one")
    void readsUnit() {
        MeasurementUnit pound = units.add(ORGANIZATION, "Libra", "lb", MeasurementUnitStatus.INACTIVE, 2);

        StepVerifier.create(useCase.execute(new FindMeasurementUnitQuery(ADMINISTRATOR, pound.id())))
                .expectNext(pound)
                .verifyComplete();
    }

    @Test
    @DisplayName("FR-CAT-004: a unit of another organization or that does not exist is not found")
    void notFound() {
        MeasurementUnit foreign = units.add(UUID.fromString("00000000-0000-0000-0000-0000000000c2"), "Libra", "lb",
                MeasurementUnitStatus.ACTIVE, 0);

        StepVerifier.create(useCase.execute(new FindMeasurementUnitQuery(ADMINISTRATOR, foreign.id())))
                .verifyError(MeasurementUnitNotFoundException.class);
        StepVerifier.create(useCase.execute(new FindMeasurementUnitQuery(ADMINISTRATOR, UUID.randomUUID())))
                .verifyError(MeasurementUnitNotFoundException.class);
    }

    @Test
    @DisplayName("FR-CAT-004: any other role is denied, and the query needs its requester and its unit")
    void deniedOrIncomplete() {
        MeasurementUnit kilogram = units.add(ORGANIZATION, "Kilogramo", "kg", MeasurementUnitStatus.ACTIVE, 0);

        StepVerifier.create(useCase.execute(
                        new FindMeasurementUnitQuery(RequesterFixtures.seller(USER, ORGANIZATION), kilogram.id())))
                .verifyError(AccessDeniedException.class);
        assertThatThrownBy(() -> new FindMeasurementUnitQuery(null, kilogram.id()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new FindMeasurementUnitQuery(ADMINISTRATOR, null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
