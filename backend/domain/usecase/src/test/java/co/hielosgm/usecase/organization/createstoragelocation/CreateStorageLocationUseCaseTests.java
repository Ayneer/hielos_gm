package co.hielosgm.usecase.organization.createstoragelocation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.hielosgm.model.audit.entity.AuditEntry;
import co.hielosgm.model.idempotency.exception.IdempotencyKeyReusedException;
import co.hielosgm.model.idempotency.value.IdempotencyKeyValue;
import co.hielosgm.model.organization.entity.Site;
import co.hielosgm.model.organization.enums.InventoryUnit;
import co.hielosgm.model.organization.enums.StorageLocationStatus;
import co.hielosgm.model.organization.exception.SiteNotFoundException;
import co.hielosgm.model.organization.exception.StorageCapacityInvalidException;
import co.hielosgm.model.organization.exception.StorageUnitInvalidException;
import co.hielosgm.model.organization.exception.StorageLocationNameInvalidException;
import co.hielosgm.model.shared.exception.AccessDeniedException;
import co.hielosgm.model.shared.exception.ActiveSiteRequiredException;
import co.hielosgm.model.shared.value.RequesterValue;
import co.hielosgm.usecase.audit.recordaudit.RecordAuditUseCase;
import co.hielosgm.usecase.idempotency.applyidempotency.ApplyIdempotencyUseCase;
import co.hielosgm.usecase.organization.InMemoryIdempotencyRecords;
import co.hielosgm.usecase.organization.InMemorySites;
import co.hielosgm.usecase.organization.InMemoryStorageLocations;
import co.hielosgm.usecase.organization.RequesterFixtures;
import co.hielosgm.usecase.organization.findsite.FindSiteUseCase;
import java.math.BigDecimal;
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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

/**
 * FR-ORG-002: only the administrator creates storage locations, always in the active site, once per
 * idempotency key, and the creation is audited. Tested with doubles of the gateways, without database.
 */
class CreateStorageLocationUseCaseTests {

    private static final Instant NOW = Instant.parse("2026-12-19T15:00:00Z");
    private static final UUID USER = UUID.fromString("00000000-0000-0000-0000-0000000000b1");
    private static final UUID ORGANIZATION = UUID.fromString("00000000-0000-0000-0000-0000000000c1");
    private static final RequesterValue ADMINISTRATOR = RequesterFixtures.administrator(USER, ORGANIZATION);
    private static final IdempotencyKeyValue KEY =
            new IdempotencyKeyValue(UUID.fromString("7f3c2a9e-1b4d-4c8e-9a6f-2d5e8b1c0a73"));

    private final InMemorySites sites = new InMemorySites();
    private final InMemoryStorageLocations locations = new InMemoryStorageLocations();
    private final InMemoryIdempotencyRecords records = new InMemoryIdempotencyRecords();
    private final List<AuditEntry> events = new ArrayList<>();
    private final CreateStorageLocationUseCase useCase = new CreateStorageLocationUseCase(locations,
            new FindSiteUseCase(sites), new ApplyIdempotencyUseCase(records, Object::toString),
            new RecordAuditUseCase(entry -> Mono.fromRunnable(() -> events.add(entry)),
                    Clock.fixed(NOW, ZoneOffset.UTC)));
    private Site north;

    @BeforeEach
    void addSite() {
        north = sites.add(ORGANIZATION, "Sede norte", 0);
    }

    @Test
    @DisplayName("FR-ORG-002: the administrator creates an active storage location in kg in the active site, audited")
    void administratorCreatesInActiveSite() {
        CreateStorageLocationResult result = useCase.execute(
                new CreateStorageLocationCommand(ADMINISTRATOR, north.id(), KEY, " Congelador 1 ", "KG", "204"))
                .block();

        assertThat(result).isEqualTo(new CreateStorageLocationResult(locations.saved.getFirst().id(), north.id(),
                "Congelador 1", InventoryUnit.KG, new BigDecimal("204.000"), StorageLocationStatus.ACTIVE, 0));
        assertThat(locations.saved).singleElement().satisfies(location -> {
            assertThat(location.organizationId()).isEqualTo(ORGANIZATION);
            assertThat(location.siteId()).isEqualTo(north.id());
        });
        assertThat(events).singleElement().isEqualTo(new AuditEntry("storage-location", result.id().toString(),
                "organization.create-storage-location", Map.of(), Map.of("siteId", north.id().toString(),
                        "name", "Congelador 1", "capacity", "204.000", "inventoryUnit", "KG"), USER, NOW, null));
    }

    @Test
    @DisplayName("FR-ORG-002: any other role is denied before the site and the data are checked")
    void otherRoleIsDenied() {
        RequesterValue seller = RequesterFixtures.sellerOf(USER, ORGANIZATION, north.id());

        StepVerifier.create(useCase.execute(
                        new CreateStorageLocationCommand(seller, north.id(), KEY, "Congelador 1", "KG", "204")))
                .verifyError(AccessDeniedException.class);
        StepVerifier.create(useCase.execute(new CreateStorageLocationCommand(seller, null, KEY, " ", "KG", "0")))
                .verifyError(AccessDeniedException.class);

        assertThat(locations.saved).isEmpty();
        assertThat(records.claimed).isEmpty();
        assertThat(events).isEmpty();
    }

    @Test
    @DisplayName("FR-ORG-002: without active site, or with a site that is not of the organization, nothing is saved")
    void needsActiveSiteOfTheOrganization() {
        Site foreign = sites.add(UUID.fromString("00000000-0000-0000-0000-0000000000c2"), "Sede ajena", 0);

        StepVerifier.create(useCase.execute(
                        new CreateStorageLocationCommand(ADMINISTRATOR, null, KEY, "Congelador 1", "KG", "204")))
                .verifyError(ActiveSiteRequiredException.class);
        StepVerifier.create(useCase.execute(
                        new CreateStorageLocationCommand(ADMINISTRATOR, foreign.id(), KEY, "Congelador 1", "KG",
                                "204")))
                .verifyError(SiteNotFoundException.class);

        assertThat(locations.saved).isEmpty();
        assertThat(records.claimed).isEmpty();
    }

    @Test
    @DisplayName("FR-ORG-002: a wrong name or capacity saves nothing")
    void invalidDataSavesNothing() {
        StepVerifier.create(useCase.execute(
                        new CreateStorageLocationCommand(ADMINISTRATOR, north.id(), KEY, "a".repeat(101), "KG", "204")))
                .verifyError(StorageLocationNameInvalidException.class);
        StepVerifier.create(useCase.execute(
                        new CreateStorageLocationCommand(ADMINISTRATOR, north.id(), KEY, "Congelador 1", "KG", "0")))
                .verifyError(StorageCapacityInvalidException.class);

        assertThat(locations.saved).isEmpty();
        assertThat(records.claimed).isEmpty();
    }

    @ParameterizedTest(name = "FR-ORG-002: the unit {0} is not valid")
    @NullSource
    @ValueSource(strings = {"", "kg", "LB", "UNIT"})
    @DisplayName("FR-ORG-002: a unit that is not one of the allowed ones saves nothing")
    void invalidUnitSavesNothing(String unit) {
        StepVerifier.create(useCase.execute(
                        new CreateStorageLocationCommand(ADMINISTRATOR, north.id(), KEY, "Congelador 1", unit, "204")))
                .verifyError(StorageUnitInvalidException.class);

        assertThat(locations.saved).isEmpty();
        assertThat(records.claimed).isEmpty();
    }

    @Test
    @DisplayName("FR-ORG-002: a retry with the same key gets the same storage location without creating another one")
    void retryCreatesOne() {
        CreateStorageLocationResult first = useCase.execute(
                new CreateStorageLocationCommand(ADMINISTRATOR, north.id(), KEY, "Congelador 1", "KG", "204")).block();
        Site south = sites.add(ORGANIZATION, "Sede sur", 0);

        StepVerifier.create(useCase.execute(
                        new CreateStorageLocationCommand(ADMINISTRATOR, north.id(), KEY, "Congelador 1", "KG",
                                "204.000")))
                .expectNext(first)
                .verifyComplete();
        StepVerifier.create(useCase.execute(
                        new CreateStorageLocationCommand(ADMINISTRATOR, south.id(), KEY, "Congelador 1", "KG", "204")))
                .verifyError(IdempotencyKeyReusedException.class);

        assertThat(locations.saved).hasSize(1);
        assertThat(events).hasSize(1);
    }

    @Test
    @DisplayName("FR-ORG-002: the command needs its requester and its key")
    void commandNeedsRequesterAndKey() {
        assertThatThrownBy(() -> new CreateStorageLocationCommand(null, north.id(), KEY, "Congelador 1", "KG", "204"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new CreateStorageLocationCommand(ADMINISTRATOR, north.id(), null, "Congelador 1",
                "KG", "204")).isInstanceOf(IllegalArgumentException.class);
    }
}
