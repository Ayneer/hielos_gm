package co.hielosgm.usecase.organization.updatestoragelocation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import co.hielosgm.model.audit.entity.AuditEntry;
import co.hielosgm.model.catalog.entity.MeasurementUnit;
import co.hielosgm.model.catalog.enums.MeasurementUnitStatus;
import co.hielosgm.model.organization.entity.Site;
import co.hielosgm.model.organization.entity.StorageLocation;
import co.hielosgm.model.organization.exception.StorageCapacityInvalidException;
import co.hielosgm.model.organization.exception.StorageLocationNameInvalidException;
import co.hielosgm.model.organization.exception.StorageLocationNotFoundException;
import co.hielosgm.model.organization.exception.StorageUnitInvalidException;
import co.hielosgm.model.organization.value.StorageCapacityValue;
import co.hielosgm.model.organization.value.StorageLocationNameValue;
import co.hielosgm.model.shared.exception.AccessDeniedException;
import co.hielosgm.model.shared.exception.ActiveSiteRequiredException;
import co.hielosgm.model.shared.value.RequesterValue;
import co.hielosgm.usecase.audit.recordaudit.RecordAuditUseCase;
import co.hielosgm.usecase.catalog.InMemoryMeasurementUnits;
import co.hielosgm.usecase.catalog.reservemeasurementunit.ReserveMeasurementUnitUseCase;
import co.hielosgm.usecase.organization.InMemorySites;
import co.hielosgm.usecase.organization.InMemoryStorageLocations;
import co.hielosgm.usecase.organization.RequesterFixtures;
import co.hielosgm.usecase.organization.findsite.FindSiteUseCase;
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
 * FR-ORG-002: only the administrator edits the name and the capacity of a storage location, and only
 * from its own site; from another site it does not exist. FR-CAT-004: the unit can change to another
 * active unit of the organization, and the current one is kept even if it was disabled. Each change is
 * audited. Tested with doubles of the tables, without database.
 */
class UpdateStorageLocationUseCaseTests {

    private static final Instant NOW = Instant.parse("2026-12-19T16:00:00Z");
    private static final UUID USER = UUID.fromString("00000000-0000-0000-0000-0000000000b1");
    private static final UUID ORGANIZATION = UUID.fromString("00000000-0000-0000-0000-0000000000c1");
    private static final RequesterValue ADMINISTRATOR = RequesterFixtures.administrator(USER, ORGANIZATION);

    private final InMemorySites sites = new InMemorySites();
    private final InMemoryStorageLocations locations = new InMemoryStorageLocations();
    private final InMemoryMeasurementUnits units = new InMemoryMeasurementUnits();
    private final List<AuditEntry> events = new ArrayList<>();
    private final UpdateStorageLocationUseCase useCase = new UpdateStorageLocationUseCase(locations,
            new FindSiteUseCase(sites), new ReserveMeasurementUnitUseCase(units),
            new RecordAuditUseCase(entry -> Mono.fromRunnable(() -> events.add(entry)),
                    Clock.fixed(NOW, ZoneOffset.UTC)));
    private Site north;
    private Site south;
    private MeasurementUnit kilogram;
    private MeasurementUnit pound;
    private StorageLocation freezer;

    @BeforeEach
    void addData() {
        north = sites.add(ORGANIZATION, "Sede norte", 0);
        south = sites.add(ORGANIZATION, "Sede sur", 0);
        kilogram = units.add(ORGANIZATION, "Kilogramo", "kg", MeasurementUnitStatus.ACTIVE, 0);
        pound = units.add(ORGANIZATION, "Libra", "lb", MeasurementUnitStatus.ACTIVE, 0);
        freezer = locations.create(StorageLocation.create(ORGANIZATION, north.id(),
                new StorageLocationNameValue("Congelador 1"), kilogram.id(),
                StorageCapacityValue.parse("204"))).block();
    }

    @Test
    @DisplayName("FR-ORG-002: the administrator edits the name and the capacity from the site; the change is audited")
    void administratorEditsFromItsSite() {
        UpdateStorageLocationResult result = useCase.execute(new UpdateStorageLocationCommand(ADMINISTRATOR,
                north.id(), freezer.id(), " Congelador grande ", kilogram.id(), "250.5", 0)).block();

        StorageLocation saved = result.location();
        assertThat(saved.name().value()).isEqualTo("Congelador grande");
        assertThat(saved.capacity().value()).hasToString("250.500");
        assertThat(saved.siteId()).isEqualTo(north.id());
        assertThat(saved.version()).isEqualTo(1);
        assertThat(result.unit()).isEqualTo(kilogram);
        assertThat(events).singleElement().isEqualTo(new AuditEntry("storage-location", freezer.id().toString(),
                "organization.update-storage-location", Map.of("name", "Congelador 1", "capacity", "204.000"),
                Map.of("name", "Congelador grande", "capacity", "250.500"), USER, NOW, null));
    }

    @Test
    @DisplayName("FR-CAT-004: the unit changes to another active unit of the organization, reserved and audited")
    void unitChangesToActiveUnit() {
        UpdateStorageLocationResult result = useCase.execute(new UpdateStorageLocationCommand(ADMINISTRATOR,
                north.id(), freezer.id(), "Congelador 1", pound.id(), "204", 0)).block();

        assertThat(result.location().unitId()).isEqualTo(pound.id());
        assertThat(result.unit()).isEqualTo(pound);
        assertThat(units.lockedToAssign).containsExactly(pound.id());
        assertThat(events).singleElement().satisfies(event -> {
            assertThat(event.previousValue()).isEqualTo(Map.of("unitId", kilogram.id().toString()));
            assertThat(event.newValue()).isEqualTo(Map.of("unitId", pound.id().toString()));
        });
    }

    @Test
    @DisplayName("FR-CAT-004: the current unit is kept even if it was disabled; another disabled, foreign, missing"
            + " or unknown unit saves nothing")
    void unitRules() {
        units.update(kilogram.change(kilogram.name(), kilogram.symbol(), MeasurementUnitStatus.INACTIVE, 0)).block();
        MeasurementUnit bag = units.add(ORGANIZATION, "Bolsa", "bl", MeasurementUnitStatus.INACTIVE, 0);
        MeasurementUnit foreign = units.add(UUID.fromString("00000000-0000-0000-0000-0000000000c2"), "Gramo", "g",
                MeasurementUnitStatus.ACTIVE, 0);

        StepVerifier.create(useCase.execute(new UpdateStorageLocationCommand(ADMINISTRATOR, north.id(),
                        freezer.id(), "Congelador A", kilogram.id(), "204", 0)))
                .assertNext(result -> assertThat(result.unit().status()).isEqualTo(MeasurementUnitStatus.INACTIVE))
                .verifyComplete();
        for (UUID unit : new UUID[] {bag.id(), foreign.id(), UUID.randomUUID(), null}) {
            StepVerifier.create(useCase.execute(new UpdateStorageLocationCommand(ADMINISTRATOR, north.id(),
                            freezer.id(), "Congelador B", unit, "204", 1)))
                    .verifyError(StorageUnitInvalidException.class);
        }

        assertThat(locations.saved).singleElement().satisfies(location -> {
            assertThat(location.unitId()).isEqualTo(kilogram.id());
            assertThat(location.name().value()).isEqualTo("Congelador A");
        });
        assertThat(events).hasSize(1);
    }

    @Test
    @DisplayName("FR-ORG-002: only the capacity changes, so the audit keeps only the capacity")
    void auditKeepsOnlyChangedFields() {
        useCase.execute(new UpdateStorageLocationCommand(ADMINISTRATOR, north.id(), freezer.id(), "Congelador 1",
                kilogram.id(), "180", 0)).block();
        useCase.execute(new UpdateStorageLocationCommand(ADMINISTRATOR, north.id(), freezer.id(), "Congelador A",
                kilogram.id(), "180", 1)).block();

        assertThat(events).extracting(AuditEntry::previousValue, AuditEntry::newValue).containsExactly(
                tuple(Map.of("capacity", "204.000"), Map.of("capacity", "180.000")),
                tuple(Map.of("name", "Congelador 1"), Map.of("name", "Congelador A")));
    }

    @Test
    @DisplayName("FR-ORG-002: from another site the storage location is not found and nothing changes")
    void otherSiteIsNotFound() {
        StepVerifier.create(useCase.execute(new UpdateStorageLocationCommand(ADMINISTRATOR, south.id(),
                        freezer.id(), "Congelador ajeno", kilogram.id(), "10", 0)))
                .verifyError(StorageLocationNotFoundException.class);

        assertThat(locations.saved).singleElement().isEqualTo(freezer);
        assertThat(events).isEmpty();
    }

    @Test
    @DisplayName("FR-ORG-002: the same name, unit and capacity change nothing and audit nothing")
    void sameDataChangesNothing() {
        StepVerifier.create(useCase.execute(new UpdateStorageLocationCommand(ADMINISTRATOR, north.id(),
                        freezer.id(), "Congelador 1", kilogram.id(), "204.0", 0)))
                .expectNext(new UpdateStorageLocationResult(freezer, kilogram))
                .verifyComplete();

        assertThat(events).isEmpty();
    }

    @Test
    @DisplayName("FR-ORG-002: an old version is rejected and nothing is audited")
    void oldVersionIsRejected() {
        useCase.execute(new UpdateStorageLocationCommand(ADMINISTRATOR, north.id(), freezer.id(), "Congelador 2",
                kilogram.id(), "204", 0)).block();

        StepVerifier.create(useCase.execute(new UpdateStorageLocationCommand(ADMINISTRATOR, north.id(),
                        freezer.id(), "Congelador 3", kilogram.id(), "204", 0)))
                .verifyError(IllegalStateException.class);
        assertThat(events).hasSize(1);
    }

    @Test
    @DisplayName("FR-ORG-002: another role is denied, a missing site is required and wrong data saves nothing")
    void rulesBeforeSaving() {
        StepVerifier.create(useCase.execute(new UpdateStorageLocationCommand(
                        RequesterFixtures.sellerOf(USER, ORGANIZATION, north.id()), north.id(), freezer.id(),
                        "Congelador", kilogram.id(), "10", 0)))
                .verifyError(AccessDeniedException.class);
        StepVerifier.create(useCase.execute(new UpdateStorageLocationCommand(ADMINISTRATOR, null, freezer.id(),
                        "Congelador", kilogram.id(), "10", 0)))
                .verifyError(ActiveSiteRequiredException.class);
        StepVerifier.create(useCase.execute(new UpdateStorageLocationCommand(ADMINISTRATOR, north.id(),
                        freezer.id(), " ", kilogram.id(), "10", 0)))
                .verifyError(StorageLocationNameInvalidException.class);
        StepVerifier.create(useCase.execute(new UpdateStorageLocationCommand(ADMINISTRATOR, north.id(),
                        freezer.id(), "Congelador", kilogram.id(), "-1", 0)))
                .verifyError(StorageCapacityInvalidException.class);

        assertThat(locations.saved).singleElement().isEqualTo(freezer);
        assertThat(events).isEmpty();
    }

    @Test
    @DisplayName("FR-ORG-002: the command needs its requester and the storage location; the result its data")
    void commandNeedsRequesterAndId() {
        assertThatThrownBy(() -> new UpdateStorageLocationCommand(null, north.id(), freezer.id(), "C",
                kilogram.id(), "1", 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new UpdateStorageLocationCommand(ADMINISTRATOR, north.id(), null, "C",
                kilogram.id(), "1", 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new UpdateStorageLocationResult(null, kilogram))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new UpdateStorageLocationResult(freezer, null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
