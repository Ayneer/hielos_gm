package co.hielosgm.usecase.catalog.createmeasurementunit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.hielosgm.model.audit.entity.AuditEntry;
import co.hielosgm.model.catalog.enums.MeasurementUnitStatus;
import co.hielosgm.model.catalog.exception.MeasurementUnitNameInvalidException;
import co.hielosgm.model.catalog.exception.MeasurementUnitNameTakenException;
import co.hielosgm.model.catalog.exception.MeasurementUnitSymbolInvalidException;
import co.hielosgm.model.catalog.exception.MeasurementUnitSymbolTakenException;
import co.hielosgm.model.idempotency.exception.IdempotencyKeyReusedException;
import co.hielosgm.model.idempotency.value.IdempotencyKeyValue;
import co.hielosgm.model.shared.exception.AccessDeniedException;
import co.hielosgm.model.shared.value.RequesterValue;
import co.hielosgm.usecase.audit.recordaudit.RecordAuditUseCase;
import co.hielosgm.usecase.catalog.InMemoryMeasurementUnits;
import co.hielosgm.usecase.idempotency.applyidempotency.ApplyIdempotencyUseCase;
import co.hielosgm.usecase.organization.InMemoryIdempotencyRecords;
import co.hielosgm.usecase.organization.RequesterFixtures;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

/**
 * FR-CAT-004: only the administrator creates measurement units, with a name and a symbol unique in the
 * organization, once per idempotency key, and the creation is audited. Tested with doubles of the
 * gateways, without database.
 */
class CreateMeasurementUnitUseCaseTests {

    private static final Instant NOW = Instant.parse("2026-12-19T15:00:00Z");
    private static final UUID USER = UUID.fromString("00000000-0000-0000-0000-0000000000b1");
    private static final UUID ORGANIZATION = UUID.fromString("00000000-0000-0000-0000-0000000000c1");
    private static final UUID OTHER_ORGANIZATION = UUID.fromString("00000000-0000-0000-0000-0000000000c2");
    private static final RequesterValue ADMINISTRATOR = RequesterFixtures.administrator(USER, ORGANIZATION);
    private static final IdempotencyKeyValue KEY =
            new IdempotencyKeyValue(UUID.fromString("7f3c2a9e-1b4d-4c8e-9a6f-2d5e8b1c0a73"));

    private final InMemoryMeasurementUnits units = new InMemoryMeasurementUnits();
    private final InMemoryIdempotencyRecords records = new InMemoryIdempotencyRecords();
    private final List<AuditEntry> events = new ArrayList<>();
    private final CreateMeasurementUnitUseCase useCase = new CreateMeasurementUnitUseCase(units,
            new ApplyIdempotencyUseCase(records, Object::toString),
            new RecordAuditUseCase(entry -> Mono.fromRunnable(() -> events.add(entry)),
                    Clock.fixed(NOW, ZoneOffset.UTC)));

    @Test
    @DisplayName("FR-CAT-004: the administrator creates an active unit in version 0, audited")
    void administratorCreatesUnit() {
        CreateMeasurementUnitResult result = useCase.execute(
                new CreateMeasurementUnitCommand(ADMINISTRATOR, KEY, " Kilogramo ", " kg ")).block();

        assertThat(result).isEqualTo(new CreateMeasurementUnitResult(units.saved.getFirst().id(), "Kilogramo", "kg",
                MeasurementUnitStatus.ACTIVE, 0));
        assertThat(units.saved).singleElement()
                .satisfies(unit -> assertThat(unit.organizationId()).isEqualTo(ORGANIZATION));
        assertThat(events).singleElement().isEqualTo(new AuditEntry("measurement-unit", result.id().toString(),
                "catalog.create-measurement-unit", Map.of(), Map.of("name", "Kilogramo", "symbol", "kg"), USER, NOW,
                null));
    }

    @Test
    @DisplayName("FR-CAT-004: any other role is denied before the data are checked")
    void otherRoleIsDenied() {
        RequesterValue seller = RequesterFixtures.seller(USER, ORGANIZATION);

        StepVerifier.create(useCase.execute(new CreateMeasurementUnitCommand(seller, KEY, "Kilogramo", "kg")))
                .verifyError(AccessDeniedException.class);
        StepVerifier.create(useCase.execute(new CreateMeasurementUnitCommand(seller, KEY, " ", "")))
                .verifyError(AccessDeniedException.class);

        assertThat(units.saved).isEmpty();
        assertThat(records.claimed).isEmpty();
        assertThat(events).isEmpty();
    }

    @Test
    @DisplayName("FR-CAT-004: a missing or too long name or symbol saves nothing")
    void invalidDataSavesNothing() {
        StepVerifier.create(useCase.execute(new CreateMeasurementUnitCommand(ADMINISTRATOR, KEY, "a".repeat(51), "kg")))
                .verifyError(MeasurementUnitNameInvalidException.class);
        StepVerifier.create(useCase.execute(new CreateMeasurementUnitCommand(ADMINISTRATOR, KEY, "Kilogramo", null)))
                .verifyError(MeasurementUnitSymbolInvalidException.class);
        StepVerifier.create(useCase.execute(
                        new CreateMeasurementUnitCommand(ADMINISTRATOR, KEY, "Kilogramo", "b".repeat(11))))
                .verifyError(MeasurementUnitSymbolInvalidException.class);

        assertThat(units.saved).isEmpty();
        assertThat(records.claimed).isEmpty();
    }

    @Test
    @DisplayName("FR-CAT-004: a name or a symbol that the organization already has, without regard to capital"
            + " letters, saves nothing; another organization may repeat them")
    void repeatedNameOrSymbol() {
        units.add(ORGANIZATION, "Kilogramo", "kg", MeasurementUnitStatus.INACTIVE, 0);
        units.add(OTHER_ORGANIZATION, "Libra", "lb", MeasurementUnitStatus.ACTIVE, 0);

        StepVerifier.create(useCase.execute(new CreateMeasurementUnitCommand(ADMINISTRATOR, KEY, "KILOGRAMO", "kgs")))
                .verifyError(MeasurementUnitNameTakenException.class);
        StepVerifier.create(useCase.execute(new CreateMeasurementUnitCommand(ADMINISTRATOR,
                        new IdempotencyKeyValue(UUID.randomUUID()), "Kilo", "KG")))
                .verifyError(MeasurementUnitSymbolTakenException.class);
        StepVerifier.create(useCase.execute(new CreateMeasurementUnitCommand(ADMINISTRATOR,
                        new IdempotencyKeyValue(UUID.randomUUID()), "Libra", "lb")))
                .expectNextCount(1)
                .verifyComplete();

        assertThat(units.saved).hasSize(3);
        assertThat(events).hasSize(1);
    }

    @Test
    @DisplayName("FR-CAT-004: a retry with the same key gets the same unit without creating another one")
    void retryCreatesOne() {
        CreateMeasurementUnitResult first = useCase.execute(
                new CreateMeasurementUnitCommand(ADMINISTRATOR, KEY, "Kilogramo", "kg")).block();

        StepVerifier.create(useCase.execute(new CreateMeasurementUnitCommand(ADMINISTRATOR, KEY, "Kilogramo ", "kg")))
                .expectNext(first)
                .verifyComplete();
        StepVerifier.create(useCase.execute(new CreateMeasurementUnitCommand(ADMINISTRATOR, KEY, "Libra", "lb")))
                .verifyError(IdempotencyKeyReusedException.class);

        assertThat(units.saved).hasSize(1);
        assertThat(events).hasSize(1);
    }

    @Test
    @DisplayName("FR-CAT-004: the command needs its requester and its key")
    void commandNeedsRequesterAndKey() {
        assertThatThrownBy(() -> new CreateMeasurementUnitCommand(null, KEY, "Kilogramo", "kg"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new CreateMeasurementUnitCommand(ADMINISTRATOR, null, "Kilogramo", "kg"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
