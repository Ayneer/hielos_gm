package co.hielosgm;

import static org.assertj.core.api.Assertions.assertThat;

import auditfixture.AuditFixtureConfiguration;
import auditfixture.drivenadapter.checkpoint.finance.PaymentCheckpointAdapter;
import auditfixture.usecase.finance.correctpayment.CorrectPaymentCommand;
import auditfixture.usecase.finance.correctpayment.CorrectPaymentUseCase;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.r2dbc.core.DatabaseClient;
import reactor.test.StepVerifier;

/**
 * NFR-SEC-004: every audited action saves one event with its actor, date and changes in the same
 * transaction, and the audit log cannot be edited or deleted.
 *
 * <p>The sample module {@code finance} of {@code auditfixture} corrects payments through the real
 * module {@code audit}, against a real PostgreSQL. Its table exists only in the test migration of
 * {@code db/auditfixture}. The audit log cannot be emptied between tests, so each test uses its own
 * payment and reads only its events.
 */
@SpringBootTest
@Import({PostgresTestConfiguration.class, AuditFixtureConfiguration.class})
class AuditLogTests {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);
    private static final UUID ACTOR = UUID.fromString("00000000-0000-0000-0000-0000000000a1");
    private static final BigDecimal INITIAL_AMOUNT = new BigDecimal("100.00");

    @Autowired
    private CorrectPaymentUseCase correctPaymentUseCase;

    @Autowired
    private PaymentCheckpointAdapter checkpointsAdapter;

    @Autowired
    private DatabaseClient database;

    private long paymentId;

    @BeforeEach
    void createPayment() {
        paymentId = ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE);
        run("INSERT INTO " + AuditFixtureConfiguration.SCHEMA + ".payment (id, amount) VALUES (" + paymentId + ", "
                + INITIAL_AMOUNT + ")");
    }

    @Test
    @DisplayName("NFR-SEC-004: a financial correction saves one event with its actor, date, changes and reason")
    void correctionSavesOneEvent() {
        Instant before = Instant.now().truncatedTo(ChronoUnit.MICROS);

        StepVerifier.create(correctPaymentUseCase.execute(correction("80.00", "Typing error")))
                .verifyComplete();

        List<Map<String, Object>> events = events();
        assertThat(events).singleElement().satisfies(event -> {
            assertThat(event).containsEntry("entity_type", "payment")
                    .containsEntry("action", "finance.correct-payment")
                    .containsEntry("created_by", ACTOR)
                    .containsEntry("reason", "Typing error")
                    .containsEntry("previous_amount", "100.00")
                    .containsEntry("new_amount", "80.00");
            assertThat(event.get("id")).isInstanceOf(UUID.class);
            assertThat(((OffsetDateTime) event.get("created_at")).toInstant())
                    .isBetween(before, Instant.now());
        });
        assertThat(amount()).isEqualByComparingTo("80.00");
    }

    @Test
    @DisplayName("NFR-SEC-004: the event keeps only the changed fields")
    void eventKeepsOnlyChangedFields() {
        correctPaymentUseCase.execute(correction("80.00", null)).block(TIMEOUT);

        assertThat(events()).singleElement().satisfies(event -> {
            assertThat(event).containsEntry("previous_fields", "[\"amount\"]")
                    .containsEntry("new_fields", "[\"amount\"]");
            assertThat(event.get("reason")).isNull();
        });
    }

    @Test
    @DisplayName("NFR-SEC-004: each action generates its own event")
    void eachActionGeneratesAnEvent() {
        correctPaymentUseCase.execute(correction("80.00", null)).block(TIMEOUT);
        correctPaymentUseCase.execute(correction("75.50", null)).block(TIMEOUT);

        List<Map<String, Object>> events = events();
        assertThat(events).extracting(event -> event.get("new_amount")).containsExactly("80.00", "75.50");
        assertThat(events).extracting(event -> event.get("id")).doesNotHaveDuplicates();
    }

    @Test
    @DisplayName("NFR-SEC-004: an action that fails after its event leaves neither the change nor the event")
    void failedActionLeavesNoEvent() {
        checkpointsAdapter.failNextAfterAudit();

        StepVerifier.create(correctPaymentUseCase.execute(correction("80.00", null)))
                .expectErrorMessage("failure after the audit event")
                .verify(TIMEOUT);

        assertThat(events()).isEmpty();
        assertThat(amount()).isEqualByComparingTo(INITIAL_AMOUNT);
    }

    @Test
    @DisplayName("NFR-SEC-004: an event that cannot be saved, here without actor, undoes the action")
    void invalidEventUndoesTheAction() {
        StepVerifier.create(correctPaymentUseCase.execute(new CorrectPaymentCommand(paymentId, new BigDecimal("80.00"),
                        null, null)))
                .expectError(IllegalArgumentException.class)
                .verify(TIMEOUT);

        assertThat(events()).isEmpty();
        assertThat(amount()).isEqualByComparingTo(INITIAL_AMOUNT);
    }

    @Test
    @DisplayName("NFR-SEC-004: an event cannot be edited, not even with a direct UPDATE")
    void eventCannotBeUpdated() {
        correctPaymentUseCase.execute(correction("80.00", null)).block(TIMEOUT);

        assertRejected("UPDATE audit.audit_log SET reason = 'changed' WHERE entity_id = '" + paymentId + "'");

        assertThat(events()).singleElement().satisfies(event -> assertThat(event.get("reason")).isNull());
    }

    @Test
    @DisplayName("NFR-SEC-004: an event cannot be deleted, not even with a direct DELETE")
    void eventCannotBeDeleted() {
        correctPaymentUseCase.execute(correction("80.00", null)).block(TIMEOUT);

        assertRejected("DELETE FROM audit.audit_log WHERE entity_id = '" + paymentId + "'");

        assertThat(events()).hasSize(1);
    }

    @Test
    @DisplayName("NFR-SEC-004: the audit log cannot be emptied with TRUNCATE")
    void logCannotBeTruncated() {
        correctPaymentUseCase.execute(correction("80.00", null)).block(TIMEOUT);

        assertRejected("TRUNCATE audit.audit_log");

        assertThat(events()).hasSize(1);
    }

    private CorrectPaymentCommand correction(String amount, String reason) {
        return new CorrectPaymentCommand(paymentId, new BigDecimal(amount), ACTOR, reason);
    }

    private void assertRejected(String sql) {
        StepVerifier.create(database.sql(sql).then())
                .expectErrorSatisfies(error -> assertThat(error).hasMessageContaining("append-only"))
                .verify(TIMEOUT);
    }

    private List<Map<String, Object>> events() {
        return database.sql("SELECT id, entity_type, action, created_by, created_at, reason,"
                        + " previous_value ->> 'amount' AS previous_amount, new_value ->> 'amount' AS new_amount,"
                        + " CAST(jsonb_path_query_array(previous_value, '$.keyvalue().key') AS text)"
                        + " AS previous_fields,"
                        + " CAST(jsonb_path_query_array(new_value, '$.keyvalue().key') AS text) AS new_fields"
                        + " FROM audit.audit_log WHERE entity_type = 'payment' AND entity_id = :entityId"
                        + " ORDER BY created_at, new_value ->> 'amount' DESC")
                .bind("entityId", String.valueOf(paymentId))
                .fetch()
                .all()
                .collectList()
                .block(TIMEOUT);
    }

    private BigDecimal amount() {
        return database.sql("SELECT amount FROM " + AuditFixtureConfiguration.SCHEMA + ".payment WHERE id = :id")
                .bind("id", paymentId)
                .map((row, metadata) -> row.get("amount", BigDecimal.class))
                .one()
                .block(TIMEOUT);
    }

    private void run(String sql) {
        database.sql(sql).then().block(TIMEOUT);
    }
}
