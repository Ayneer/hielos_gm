package co.hielosgm.model.audit.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * NFR-SEC-004: an audit event always says who did what, when, and which fields changed, and never
 * carries unchanged fields or sensitive data.
 */
class AuditEntryTests {

    private static final UUID ACTOR = UUID.fromString("00000000-0000-0000-0000-0000000000a1");
    private static final Instant NOW = Instant.parse("2026-12-14T15:30:00Z");
    private static final Map<String, Object> PREVIOUS = Map.of("amount", new BigDecimal("100.00"));
    private static final Map<String, Object> NEW = Map.of("amount", new BigDecimal("80.00"));

    @Test
    @DisplayName("NFR-SEC-004: an event keeps the actor, the date, the action and the changed fields")
    void keepsEveryField() {
        AuditEntry entry = new AuditEntry("payment", "42", "finance.correct-payment", PREVIOUS, NEW, ACTOR, NOW,
                "Typing error");

        assertThat(entry.entityType()).isEqualTo("payment");
        assertThat(entry.entityId()).isEqualTo("42");
        assertThat(entry.action()).isEqualTo("finance.correct-payment");
        assertThat(entry.previousValue()).isEqualTo(PREVIOUS);
        assertThat(entry.newValue()).isEqualTo(NEW);
        assertThat(entry.createdBy()).isEqualTo(ACTOR);
        assertThat(entry.createdAt()).isEqualTo(NOW);
        assertThat(entry.reason()).isEqualTo("Typing error");
    }

    @Test
    @DisplayName("NFR-SEC-004: the reason is optional")
    void reasonIsOptional() {
        assertThat(entry(PREVIOUS, NEW, null).reason()).isNull();
    }

    @ParameterizedTest(name = "NFR-SEC-004: the reason \"{0}\" is rejected when given")
    @ValueSource(strings = {"", "   "})
    void rejectsBlankReason(String reason) {
        assertThatThrownBy(() -> entry(PREVIOUS, NEW, reason)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("NFR-SEC-004: an event without actor or date is rejected")
    void rejectsMissingActorOrDate() {
        assertThatThrownBy(() -> new AuditEntry("payment", "42", "finance.correct-payment", PREVIOUS, NEW,
                null, NOW, null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new AuditEntry("payment", "42", "finance.correct-payment", PREVIOUS, NEW,
                ACTOR, null, null)).isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest(name = "NFR-SEC-004: the entity type, entity id or action \"{0}\" is rejected")
    @NullSource
    @ValueSource(strings = {"", "   "})
    void rejectsMissingEntityOrAction(String text) {
        assertThatThrownBy(() -> new AuditEntry(text, "42", "finance.correct-payment", PREVIOUS, NEW, ACTOR,
                NOW, null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new AuditEntry("payment", text, "finance.correct-payment", PREVIOUS, NEW, ACTOR,
                NOW, null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new AuditEntry("payment", "42", text, PREVIOUS, NEW, ACTOR, NOW, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("NFR-SEC-004: missing previous or new values are rejected; an empty side is allowed")
    void requiresBothSides() {
        assertThatThrownBy(() -> entry(null, NEW, null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> entry(PREVIOUS, null, null)).isInstanceOf(IllegalArgumentException.class);

        assertThat(entry(Map.of(), NEW, null).previousValue()).isEmpty();
        assertThat(entry(PREVIOUS, Map.of(), null).newValue()).isEmpty();
    }

    @Test
    @DisplayName("NFR-SEC-004: an event without any change is rejected")
    void rejectsNoChange() {
        assertThatThrownBy(() -> entry(Map.of(), Map.of(), null)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("NFR-SEC-004: a field that did not change is rejected, so only changed fields are saved")
    void rejectsUnchangedField() {
        Map<String, Object> previous = Map.of("amount", new BigDecimal("100.00"), "method", "CASH");
        Map<String, Object> changed = Map.of("amount", new BigDecimal("80.00"), "method", "CASH");

        assertThatThrownBy(() -> entry(previous, changed, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("method");
    }

    @Test
    @DisplayName("NFR-SEC-004: a field that goes from empty to a value, or back, is a change")
    void emptyValueIsAChange() {
        Map<String, Object> empty = new HashMap<>();
        empty.put("note", null);

        AuditEntry entry = entry(empty, Map.of("note", "Paid at the plant"), null);

        assertThat(entry.previousValue()).containsEntry("note", null);
        assertThat(entry.newValue()).containsEntry("note", "Paid at the plant");
    }

    @ParameterizedTest(name = "NFR-SEC-004: the sensitive field \"{0}\" is rejected")
    @ValueSource(strings = {"password", "passwordHash", "NewPassword", "resetToken", "clientSecret"})
    void rejectsSensitiveField(String field) {
        assertThatThrownBy(() -> entry(Map.of(), Map.of(field, "x"), null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(field);
        assertThatThrownBy(() -> entry(Map.of(field, "x"), Map.of(), null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("NFR-SEC-004: a sensitive field inside a nested value is rejected")
    void rejectsNestedSensitiveField() {
        Map<String, Object> nested = Map.of("user", Map.of("name", "Ana", "passwordHash", "x"));

        assertThatThrownBy(() -> entry(Map.of(), nested, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("passwordHash");
        assertThat(entry(Map.of(), Map.of("user", Map.of("name", "Ana")), null).newValue()).containsKey("user");
    }

    @Test
    @DisplayName("NFR-SEC-004: the saved changes cannot be modified afterwards")
    void changesAreImmutable() {
        Map<String, Object> changed = new LinkedHashMap<>(NEW);
        AuditEntry entry = entry(PREVIOUS, changed, null);
        changed.put("amount", new BigDecimal("1.00"));

        assertThat(entry.newValue()).isEqualTo(NEW);
        assertThatThrownBy(() -> entry.newValue().put("amount", BigDecimal.ONE))
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> entry.previousValue().clear()).isInstanceOf(UnsupportedOperationException.class);
    }

    private static AuditEntry entry(Map<String, Object> previous, Map<String, Object> changed, String reason) {
        return new AuditEntry("payment", "42", "finance.correct-payment", previous, changed, ACTOR, NOW, reason);
    }
}
