package co.hielosgm.usecase.organization.createsite;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.hielosgm.model.audit.entity.AuditEntry;
import co.hielosgm.model.idempotency.entity.IdempotencyRecord;
import co.hielosgm.model.idempotency.exception.IdempotencyKeyReusedException;
import co.hielosgm.model.idempotency.gateways.repository.IdempotencyRecordRepository;
import co.hielosgm.model.idempotency.value.IdempotencyKeyValue;
import co.hielosgm.model.idempotency.value.StoredOutcomeValue;
import co.hielosgm.model.organization.enums.SiteStatus;
import co.hielosgm.model.organization.exception.SiteNameInvalidException;
import co.hielosgm.model.organization.exception.SiteNameTakenException;
import co.hielosgm.model.shared.exception.AccessDeniedException;
import co.hielosgm.model.shared.value.RequesterValue;
import co.hielosgm.usecase.audit.recordaudit.RecordAuditUseCase;
import co.hielosgm.usecase.idempotency.applyidempotency.ApplyIdempotencyUseCase;
import co.hielosgm.usecase.organization.InMemorySites;
import co.hielosgm.usecase.organization.RequesterFixtures;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

/**
 * FR-ORG-003: only the administrator creates sites, once per idempotency key, with a valid name that the
 * organization does not have yet, and the creation is audited. Tested with doubles of the gateways,
 * without database.
 */
class CreateSiteUseCaseTests {

    private static final Instant NOW = Instant.parse("2026-12-18T21:00:00Z");
    private static final UUID USER = UUID.fromString("00000000-0000-0000-0000-0000000000b1");
    private static final UUID ORGANIZATION = UUID.fromString("00000000-0000-0000-0000-0000000000c1");
    private static final RequesterValue ADMINISTRATOR = RequesterFixtures.administrator(USER, ORGANIZATION);
    private static final IdempotencyKeyValue KEY =
            new IdempotencyKeyValue(UUID.fromString("7f3c2a9e-1b4d-4c8e-9a6f-2d5e8b1c0a73"));

    private final InMemorySites sites = new InMemorySites();
    private final InMemoryRecords records = new InMemoryRecords();
    private final List<AuditEntry> events = new ArrayList<>();
    private final CreateSiteUseCase useCase = new CreateSiteUseCase(sites,
            new ApplyIdempotencyUseCase(records, Object::toString),
            new RecordAuditUseCase(entry -> Mono.fromRunnable(() -> events.add(entry)),
                    Clock.fixed(NOW, ZoneOffset.UTC)));

    @Test
    @DisplayName("FR-ORG-003: the administrator creates an active site in version 0 and the creation is audited")
    void administratorCreatesSite() {
        CreateSiteResult result =
                useCase.execute(new CreateSiteCommand(ADMINISTRATOR, KEY, "  Sede principal ")).block();

        assertThat(result).isEqualTo(new CreateSiteResult(sites.saved.getFirst().id(), "Sede principal",
                SiteStatus.ACTIVE, 0));
        assertThat(sites.saved).singleElement().satisfies(site -> {
            assertThat(site.organizationId()).isEqualTo(ORGANIZATION);
            assertThat(site.name().value()).isEqualTo("Sede principal");
        });
        assertThat(events).singleElement().isEqualTo(new AuditEntry("site", result.id().toString(),
                "organization.create-site", Map.of(), Map.of("name", "Sede principal"), USER, NOW, null));
    }

    @Test
    @DisplayName("FR-ORG-003: any other role is denied before the name is checked, and nothing is saved")
    void otherRoleIsDenied() {
        RequesterValue seller = RequesterFixtures.seller(USER, ORGANIZATION);

        StepVerifier.create(useCase.execute(new CreateSiteCommand(seller, KEY, "Sede principal")))
                .verifyError(AccessDeniedException.class);
        StepVerifier.create(useCase.execute(new CreateSiteCommand(seller, KEY, " ")))
                .verifyError(AccessDeniedException.class);

        assertThat(sites.saved).isEmpty();
        assertThat(records.claimed).isEmpty();
        assertThat(events).isEmpty();
    }

    @Test
    @DisplayName("FR-ORG-003: an empty or too long name saves nothing")
    void invalidNameSavesNothing() {
        StepVerifier.create(useCase.execute(new CreateSiteCommand(ADMINISTRATOR, KEY, null)))
                .verifyError(SiteNameInvalidException.class);
        StepVerifier.create(useCase.execute(new CreateSiteCommand(ADMINISTRATOR, KEY, "a".repeat(101))))
                .verifyError(SiteNameInvalidException.class);

        assertThat(sites.saved).isEmpty();
        assertThat(records.claimed).isEmpty();
    }

    @Test
    @DisplayName("FR-ORG-003: a name that the organization already has, with other capital letters, is taken")
    void takenNameSavesNothing() {
        sites.add(ORGANIZATION, "Sede Norte", 0);

        StepVerifier.create(useCase.execute(new CreateSiteCommand(ADMINISTRATOR, KEY, "sede norte")))
                .verifyError(SiteNameTakenException.class);

        assertThat(sites.saved).hasSize(1);
        assertThat(events).isEmpty();
    }

    @Test
    @DisplayName("FR-ORG-003: the same name in another organization is not taken")
    void sameNameInOtherOrganization() {
        sites.add(UUID.fromString("00000000-0000-0000-0000-0000000000c2"), "Sede norte", 0);

        StepVerifier.create(useCase.execute(new CreateSiteCommand(ADMINISTRATOR, KEY, "Sede norte")))
                .expectNextCount(1)
                .verifyComplete();
    }

    @Test
    @DisplayName("FR-ORG-003: a retry with the same key gets the same site without creating another one")
    void retryCreatesOneSite() {
        CreateSiteResult first = useCase.execute(new CreateSiteCommand(ADMINISTRATOR, KEY, "Sede principal")).block();

        StepVerifier.create(useCase.execute(new CreateSiteCommand(ADMINISTRATOR, KEY, "Sede principal")))
                .expectNext(first)
                .verifyComplete();
        StepVerifier.create(useCase.execute(new CreateSiteCommand(ADMINISTRATOR, KEY, "Otra sede")))
                .verifyError(IdempotencyKeyReusedException.class);

        assertThat(sites.saved).hasSize(1);
        assertThat(events).hasSize(1);
    }

    @Test
    @DisplayName("FR-ORG-003: the command needs its requester and its key")
    void commandNeedsRequesterAndKey() {
        assertThatThrownBy(() -> new CreateSiteCommand(null, KEY, "Sede"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new CreateSiteCommand(ADMINISTRATOR, null, "Sede"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    /**
     * A double of the idempotency table that keeps the claimed keys and their results.
     */
    private static final class InMemoryRecords implements IdempotencyRecordRepository {

        private final Map<List<Object>, IdempotencyRecord> claimed = new HashMap<>();
        private final Map<List<Object>, Optional<Object>> stored = new HashMap<>();

        @Override
        public Mono<Boolean> saveKeyIfAbsent(IdempotencyRecord record) {
            return Mono.fromSupplier(() -> claimed.putIfAbsent(id(record), record) == null);
        }

        @Override
        public Mono<Void> saveResult(IdempotencyRecord record, Object result) {
            return Mono.fromRunnable(() -> stored.put(id(record), Optional.ofNullable(result)));
        }

        @Override
        public <T> Mono<StoredOutcomeValue<T>> findStoredOutcome(IdempotencyRecord record, Class<T> resultType) {
            return Mono.justOrEmpty(claimed.get(id(record)))
                    .map(saved -> new StoredOutcomeValue<>(saved, stored.get(id(record)).map(resultType::cast)));
        }

        private static List<Object> id(IdempotencyRecord record) {
            return List.of(record.organizationId(), record.key());
        }
    }
}
