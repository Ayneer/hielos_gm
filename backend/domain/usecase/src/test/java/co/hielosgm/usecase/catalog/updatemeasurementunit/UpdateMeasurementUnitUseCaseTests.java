package co.hielosgm.usecase.catalog.updatemeasurementunit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import co.hielosgm.model.audit.entity.AuditEntry;
import co.hielosgm.model.catalog.entity.MeasurementUnit;
import co.hielosgm.model.catalog.enums.MeasurementUnitStatus;
import co.hielosgm.model.catalog.exception.MeasurementUnitNameInvalidException;
import co.hielosgm.model.catalog.exception.MeasurementUnitNameTakenException;
import co.hielosgm.model.catalog.exception.MeasurementUnitNotFoundException;
import co.hielosgm.model.catalog.exception.MeasurementUnitSymbolInvalidException;
import co.hielosgm.model.catalog.exception.MeasurementUnitSymbolTakenException;
import co.hielosgm.model.shared.exception.AccessDeniedException;
import co.hielosgm.model.shared.value.RequesterValue;
import co.hielosgm.usecase.audit.recordaudit.RecordAuditUseCase;
import co.hielosgm.usecase.catalog.InMemoryMeasurementUnits;
import co.hielosgm.usecase.organization.RequesterFixtures;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

/**
 * FR-CAT-004: only the administrator edits or disables a unit, with the version that was read; the audit
 * keeps only what changed. Tested with doubles of the gateways, without database.
 */
class UpdateMeasurementUnitUseCaseTests {

    private static final Instant NOW = Instant.parse("2026-12-19T15:00:00Z");
    private static final UUID USER = UUID.fromString("00000000-0000-0000-0000-0000000000b1");
    private static final UUID ORGANIZATION = UUID.fromString("00000000-0000-0000-0000-0000000000c1");
    private static final RequesterValue ADMINISTRATOR = RequesterFixtures.administrator(USER, ORGANIZATION);
    private static final MeasurementUnitStatus ACTIVE = MeasurementUnitStatus.ACTIVE;
    private static final MeasurementUnitStatus INACTIVE = MeasurementUnitStatus.INACTIVE;

    private final InMemoryMeasurementUnits units = new InMemoryMeasurementUnits();
    private final List<AuditEntry> events = new ArrayList<>();
    private final UpdateMeasurementUnitUseCase useCase = new UpdateMeasurementUnitUseCase(units,
            new RecordAuditUseCase(entry -> Mono.fromRunnable(() -> events.add(entry)),
                    Clock.fixed(NOW, ZoneOffset.UTC)));
    private MeasurementUnit kilogram;

    @BeforeEach
    void addUnit() {
        kilogram = units.add(ORGANIZATION, "Kilogramo", "kg", MeasurementUnitStatus.ACTIVE, 2);
    }

    @Test
    @DisplayName("FR-CAT-004: the administrator renames a unit and changes its symbol; the version grows by one")
    void administratorEditsUnit() {
        StepVerifier.create(useCase.execute(
                        new UpdateMeasurementUnitCommand(ADMINISTRATOR, kilogram.id(), " Kilo ", "KG", ACTIVE, 2)))
                .assertNext(saved -> {
                    assertThat(saved.name().value()).isEqualTo("Kilo");
                    assertThat(saved.symbol().value()).isEqualTo("KG");
                    assertThat(saved.version()).isEqualTo(3);
                })
                .verifyComplete();
        assertThat(events).singleElement().isEqualTo(new AuditEntry("measurement-unit", kilogram.id().toString(),
                "catalog.update-measurement-unit", Map.of("name", "Kilogramo", "symbol", "kg"),
                Map.of("name", "Kilo", "symbol", "KG"), USER, NOW, null));
    }

    @Test
    @DisplayName("FR-CAT-004: disabling and enabling again changes only the state, audited")
    void disableAndEnable() {
        MeasurementUnit disabled = useCase.execute(
                new UpdateMeasurementUnitCommand(ADMINISTRATOR, kilogram.id(), "Kilogramo", "kg", INACTIVE, 2))
                .block();
        MeasurementUnit enabled = useCase.execute(
                new UpdateMeasurementUnitCommand(ADMINISTRATOR, kilogram.id(), "Kilogramo", "kg", ACTIVE, 3)).block();

        assertThat(disabled.status()).isEqualTo(MeasurementUnitStatus.INACTIVE);
        assertThat(enabled.status()).isEqualTo(MeasurementUnitStatus.ACTIVE);
        assertThat(events).extracting(AuditEntry::previousValue, AuditEntry::newValue).containsExactly(
                tuple(Map.of("status", "ACTIVE"), Map.of("status", "INACTIVE")),
                tuple(Map.of("status", "INACTIVE"), Map.of("status", "ACTIVE")));
    }

    @Test
    @DisplayName("FR-CAT-004: the same data change nothing and record nothing")
    void sameDataChangesNothing() {
        StepVerifier.create(useCase.execute(
                        new UpdateMeasurementUnitCommand(ADMINISTRATOR, kilogram.id(), "Kilogramo ", "kg", ACTIVE, 2)))
                .expectNext(kilogram)
                .verifyComplete();
        assertThat(events).isEmpty();
    }

    @Test
    @DisplayName("FR-CAT-004: a version that is no longer the last one saves nothing")
    void oldVersionIsRejected() {
        StepVerifier.create(useCase.execute(
                        new UpdateMeasurementUnitCommand(ADMINISTRATOR, kilogram.id(), "Kilo", "kg", ACTIVE, 1)))
                .verifyError(IllegalStateException.class);
        assertThat(units.saved).containsExactly(kilogram);
        assertThat(events).isEmpty();
    }

    @Test
    @DisplayName("FR-CAT-004: a repeated name or symbol, a wrong one or a missing state saves nothing")
    void rulesBeforeSaving() {
        units.add(ORGANIZATION, "Libra", "lb", MeasurementUnitStatus.ACTIVE, 0);

        StepVerifier.create(useCase.execute(
                        new UpdateMeasurementUnitCommand(ADMINISTRATOR, kilogram.id(), "LIBRA", "kg", ACTIVE, 2)))
                .verifyError(MeasurementUnitNameTakenException.class);
        StepVerifier.create(useCase.execute(
                        new UpdateMeasurementUnitCommand(ADMINISTRATOR, kilogram.id(), "Kilogramo", "LB", ACTIVE, 2)))
                .verifyError(MeasurementUnitSymbolTakenException.class);
        StepVerifier.create(useCase.execute(
                        new UpdateMeasurementUnitCommand(ADMINISTRATOR, kilogram.id(), "", "kg", ACTIVE, 2)))
                .verifyError(MeasurementUnitNameInvalidException.class);
        StepVerifier.create(useCase.execute(
                        new UpdateMeasurementUnitCommand(ADMINISTRATOR, kilogram.id(), "Kilogramo", " ", ACTIVE, 2)))
                .verifyError(MeasurementUnitSymbolInvalidException.class);
        assertThat(units.saved.getFirst()).isEqualTo(kilogram);
        assertThat(events).isEmpty();
    }

    @Test
    @DisplayName("FR-CAT-004: a unit of another organization is not found, and other roles are denied")
    void notFoundOrDenied() {
        MeasurementUnit foreign = units.add(UUID.fromString("00000000-0000-0000-0000-0000000000c2"), "Libra", "lb",
                MeasurementUnitStatus.ACTIVE, 0);

        StepVerifier.create(useCase.execute(
                        new UpdateMeasurementUnitCommand(ADMINISTRATOR, foreign.id(), "Libra", "lb", ACTIVE, 0)))
                .verifyError(MeasurementUnitNotFoundException.class);
        StepVerifier.create(useCase.execute(new UpdateMeasurementUnitCommand(
                        RequesterFixtures.seller(USER, ORGANIZATION), kilogram.id(), "Kilo", "kg", ACTIVE, 2)))
                .verifyError(AccessDeniedException.class);
        assertThat(events).isEmpty();
    }

    @Test
    @DisplayName("FR-CAT-004: the command needs its requester, its unit and its state")
    void commandNeedsItsData() {
        assertThatThrownBy(() -> new UpdateMeasurementUnitCommand(null, kilogram.id(), "Kilo", "kg", ACTIVE, 2))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new UpdateMeasurementUnitCommand(ADMINISTRATOR, null, "Kilo", "kg", ACTIVE, 2))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new UpdateMeasurementUnitCommand(ADMINISTRATOR, kilogram.id(), "Kilo", "kg", null,
                2)).isInstanceOf(IllegalArgumentException.class);
    }
}
