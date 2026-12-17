package co.hielosgm.usecase.audit.recordaudit;

import static org.assertj.core.api.Assertions.assertThat;

import co.hielosgm.model.audit.entity.AuditEntry;
import co.hielosgm.model.audit.gateways.repository.AuditLogRepository;
import java.math.BigDecimal;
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
 * NFR-SEC-004: the use case turns an action into one audit event, with the date of the injected clock.
 * Tested with a double of its gateway, without database.
 */
class RecordAuditUseCaseTests {

    private static final UUID ACTOR = UUID.fromString("00000000-0000-0000-0000-0000000000a1");
    private static final Instant NOW = Instant.parse("2026-12-14T15:30:00Z");

    private final List<AuditEntry> saved = new ArrayList<>();
    private final AuditLogRepository repository = entry -> Mono.fromRunnable(() -> saved.add(entry));
    private final RecordAuditUseCase useCase = new RecordAuditUseCase(repository, Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    @DisplayName("NFR-SEC-004: an action saves one event with its actor, the date of the clock and its changes")
    void savesOneEvent() {
        StepVerifier.create(useCase.execute(command("Typing error")))
                .verifyComplete();

        assertThat(saved).singleElement().satisfies(entry -> {
            assertThat(entry.entityType()).isEqualTo("payment");
            assertThat(entry.entityId()).isEqualTo("42");
            assertThat(entry.action()).isEqualTo("finance.correct-payment");
            assertThat(entry.previousValue()).containsEntry("amount", new BigDecimal("100.00"));
            assertThat(entry.newValue()).containsEntry("amount", new BigDecimal("80.00"));
            assertThat(entry.createdBy()).isEqualTo(ACTOR);
            assertThat(entry.createdAt()).isEqualTo(NOW);
            assertThat(entry.reason()).isEqualTo("Typing error");
        });
    }

    @Test
    @DisplayName("NFR-SEC-004: every action gets its own event")
    void everyActionGetsItsOwnEvent() {
        useCase.execute(command(null)).block();
        useCase.execute(command(null)).block();

        assertThat(saved).hasSize(2);
    }

    @Test
    @DisplayName("NFR-SEC-004: an invalid event is rejected as an error of the flow and nothing is saved")
    void invalidEventSavesNothing() {
        RecordAuditCommand sensitive = new RecordAuditCommand("user", "7", "access.change-password", Map.of(),
                Map.of("passwordHash", "x"), ACTOR, null);

        StepVerifier.create(useCase.execute(sensitive))
                .expectError(IllegalArgumentException.class)
                .verify();

        assertThat(saved).isEmpty();
    }

    @Test
    @DisplayName("NFR-SEC-004: an error of the audit log reaches the action, so the action is undone too")
    void repositoryErrorReachesTheAction() {
        RecordAuditUseCase failingRecordAuditUseCase = new RecordAuditUseCase(
                entry -> Mono.error(new IllegalStateException("audit log down")), Clock.fixed(NOW, ZoneOffset.UTC));

        StepVerifier.create(failingRecordAuditUseCase.execute(command(null)))
                .expectErrorMessage("audit log down")
                .verify();
    }

    private static RecordAuditCommand command(String reason) {
        return new RecordAuditCommand("payment", "42", "finance.correct-payment",
                Map.of("amount", new BigDecimal("100.00")), Map.of("amount", new BigDecimal("80.00")), ACTOR, reason);
    }
}
