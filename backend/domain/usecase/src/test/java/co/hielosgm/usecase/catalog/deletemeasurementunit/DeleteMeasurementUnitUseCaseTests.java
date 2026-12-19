package co.hielosgm.usecase.catalog.deletemeasurementunit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.hielosgm.model.audit.entity.AuditEntry;
import co.hielosgm.model.catalog.entity.MeasurementUnit;
import co.hielosgm.model.catalog.enums.MeasurementUnitStatus;
import co.hielosgm.model.catalog.exception.MeasurementUnitInUseException;
import co.hielosgm.model.catalog.exception.MeasurementUnitNotFoundException;
import co.hielosgm.model.shared.exception.AccessDeniedException;
import co.hielosgm.model.shared.value.RequesterValue;
import co.hielosgm.usecase.audit.recordaudit.RecordAuditUseCase;
import co.hielosgm.usecase.catalog.InMemoryMeasurementUnits;
import co.hielosgm.usecase.organization.RequesterFixtures;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

/**
 * FR-CAT-004: only the administrator deletes a unit, and only if no record uses it; the deletion is
 * audited with the data it had. Tested with doubles of the gateways, without database.
 */
class DeleteMeasurementUnitUseCaseTests {

    private static final Instant NOW = Instant.parse("2026-12-19T15:00:00Z");
    private static final UUID USER = UUID.fromString("00000000-0000-0000-0000-0000000000b1");
    private static final UUID ORGANIZATION = UUID.fromString("00000000-0000-0000-0000-0000000000c1");
    private static final RequesterValue ADMINISTRATOR = RequesterFixtures.administrator(USER, ORGANIZATION);

    private final InMemoryMeasurementUnits units = new InMemoryMeasurementUnits();
    private final Set<UUID> usedUnits = new HashSet<>();
    private final List<AuditEntry> events = new ArrayList<>();
    private final DeleteMeasurementUnitUseCase useCase = new DeleteMeasurementUnitUseCase(units,
            (organizationId, unitId) -> Mono.fromSupplier(
                    () -> organizationId.equals(ORGANIZATION) && usedUnits.contains(unitId)),
            new RecordAuditUseCase(entry -> Mono.fromRunnable(() -> events.add(entry)),
                    Clock.fixed(NOW, ZoneOffset.UTC)));
    private MeasurementUnit pound;

    @BeforeEach
    void addUnit() {
        pound = units.add(ORGANIZATION, "Libra", "lb", MeasurementUnitStatus.INACTIVE, 3);
    }

    @Test
    @DisplayName("FR-CAT-004: a unit that no record uses is deleted, locked first, and audited with its data")
    void deletesUnusedUnit() {
        StepVerifier.create(useCase.execute(new DeleteMeasurementUnitCommand(ADMINISTRATOR, pound.id())))
                .verifyComplete();

        assertThat(units.saved).isEmpty();
        assertThat(units.lockedToDelete).containsExactly(pound.id());
        assertThat(events).singleElement().isEqualTo(new AuditEntry("measurement-unit", pound.id().toString(),
                "catalog.delete-measurement-unit", Map.of("name", "Libra", "symbol", "lb", "status", "INACTIVE"),
                Map.of(), USER, NOW, null));
    }

    @Test
    @DisplayName("FR-CAT-004: a unit in use is not deleted and nothing is recorded")
    void unitInUseIsKept() {
        usedUnits.add(pound.id());

        StepVerifier.create(useCase.execute(new DeleteMeasurementUnitCommand(ADMINISTRATOR, pound.id())))
                .verifyError(MeasurementUnitInUseException.class);

        assertThat(units.saved).containsExactly(pound);
        assertThat(events).isEmpty();
    }

    @Test
    @DisplayName("FR-CAT-004: a unit of another organization, already deleted or that does not exist is not found")
    void notFound() {
        MeasurementUnit foreign = units.add(UUID.fromString("00000000-0000-0000-0000-0000000000c2"), "Libra", "lb",
                MeasurementUnitStatus.ACTIVE, 0);
        useCase.execute(new DeleteMeasurementUnitCommand(ADMINISTRATOR, pound.id())).block();

        StepVerifier.create(useCase.execute(new DeleteMeasurementUnitCommand(ADMINISTRATOR, foreign.id())))
                .verifyError(MeasurementUnitNotFoundException.class);
        StepVerifier.create(useCase.execute(new DeleteMeasurementUnitCommand(ADMINISTRATOR, pound.id())))
                .verifyError(MeasurementUnitNotFoundException.class);
        assertThat(units.saved).containsExactly(foreign);
    }

    @Test
    @DisplayName("FR-CAT-004: any other role is denied, and the command needs its requester and its unit")
    void deniedOrIncomplete() {
        StepVerifier.create(useCase.execute(
                        new DeleteMeasurementUnitCommand(RequesterFixtures.seller(USER, ORGANIZATION), pound.id())))
                .verifyError(AccessDeniedException.class);
        assertThat(units.saved).containsExactly(pound);
        assertThatThrownBy(() -> new DeleteMeasurementUnitCommand(null, pound.id()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new DeleteMeasurementUnitCommand(ADMINISTRATOR, null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
