package co.hielosgm.model.audit.entity;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * NFR-SEC-004: one event of the audit log: who did which action on which record, when, what changed
 * and why. Events are never edited or deleted.
 *
 * <p>The previous and new values hold only the fields that changed, never the whole record, and
 * never sensitive data: a field that kept its value, or whose name contains "password", "token" or
 * "secret" (also inside a nested value), is rejected. The database gives each saved event its id.
 *
 * @param entityType the kind of record that changed, for example {@code payment}
 * @param entityId the identifier of that record
 * @param action the name of the action, for example {@code finance.correct-payment}
 * @param previousValue the changed fields with their values before the action; empty when the record
 *     is created
 * @param newValue the changed fields with their values after the action; empty when the record is
 *     removed
 * @param createdBy the user who did the action
 * @param createdAt when the action was recorded
 * @param reason why the action was done, when it applies; {@code null} otherwise
 */
public record AuditEntry(String entityType, String entityId, String action,
        Map<String, Object> previousValue, Map<String, Object> newValue, UUID createdBy, Instant createdAt,
        String reason) {

    private static final List<String> SENSITIVE_NAMES = List.of("password", "token", "secret");

    /**
     * Rejects an incomplete event, an event without changes, unchanged fields and sensitive fields,
     * and keeps an unmodifiable copy of the changes.
     */
    public AuditEntry {
        if (createdBy == null || createdAt == null) {
            throw new IllegalArgumentException("The actor and the date of the audit event are required");
        }
        if (isBlank(entityType) || isBlank(entityId) || isBlank(action)) {
            throw new IllegalArgumentException("The entity type, the entity id and the action are required");
        }
        if (reason != null && reason.isBlank()) {
            throw new IllegalArgumentException("The reason must have text when it is given");
        }
        if (previousValue == null || newValue == null) {
            throw new IllegalArgumentException("The previous and new values are required; use an empty map for none");
        }
        if (previousValue.isEmpty() && newValue.isEmpty()) {
            throw new IllegalArgumentException("An audit event needs at least one changed field");
        }
        rejectSensitiveFields(previousValue);
        rejectSensitiveFields(newValue);
        rejectUnchangedFields(previousValue, newValue);
        previousValue = Collections.unmodifiableMap(new LinkedHashMap<>(previousValue));
        newValue = Collections.unmodifiableMap(new LinkedHashMap<>(newValue));
    }

    private static void rejectUnchangedFields(Map<String, Object> previous, Map<String, Object> changed) {
        for (Map.Entry<String, Object> field : previous.entrySet()) {
            if (changed.containsKey(field.getKey()) && Objects.equals(field.getValue(), changed.get(field.getKey()))) {
                throw new IllegalArgumentException("The field " + field.getKey()
                        + " did not change; the audit event keeps only changed fields");
            }
        }
    }

    private static void rejectSensitiveFields(Map<?, ?> fields) {
        for (Map.Entry<?, ?> field : fields.entrySet()) {
            String name = String.valueOf(field.getKey());
            String lowerCase = name.toLowerCase(Locale.ROOT);
            if (SENSITIVE_NAMES.stream().anyMatch(lowerCase::contains)) {
                throw new IllegalArgumentException("The field " + name + " is sensitive and cannot be audited");
            }
            if (field.getValue() instanceof Map<?, ?> nested) {
                rejectSensitiveFields(nested);
            }
        }
    }

    private static boolean isBlank(String text) {
        return text == null || text.isBlank();
    }
}
