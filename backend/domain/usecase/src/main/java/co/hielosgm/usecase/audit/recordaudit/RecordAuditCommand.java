package co.hielosgm.usecase.audit.recordaudit;

import java.util.Map;
import java.util.UUID;

/**
 * NFR-SEC-004: an action to record in the audit log.
 *
 * @param entityType the kind of record that changed, for example {@code payment}
 * @param entityId the identifier of that record
 * @param action the name of the action, for example {@code finance.correct-payment}
 * @param previousValue only the fields that changed, with their values before the action; empty when
 *     the record is created
 * @param newValue only the fields that changed, with their values after the action; empty when the
 *     record is removed
 * @param createdBy the user who did the action; it comes from the session once there is one
 * @param reason why the action was done, when it applies; {@code null} otherwise
 */
public record RecordAuditCommand(String entityType, String entityId, String action, Map<String, Object> previousValue,
        Map<String, Object> newValue, UUID createdBy, String reason) {

    /**
     * Returns the audit of a created record: only its new values, without previous values or reason.
     */
    public static RecordAuditCommand forCreatedRecord(String entityType, String entityId, String action,
            Map<String, Object> newValue, UUID createdBy) {
        return new RecordAuditCommand(entityType, entityId, action, Map.of(), newValue, createdBy, null);
    }

    /**
     * Returns the audit of a changed record: the previous and the new values of the changed fields,
     * without reason.
     */
    public static RecordAuditCommand forChangedRecord(String entityType, String entityId, String action,
            Map<String, Object> previousValue, Map<String, Object> newValue, UUID createdBy) {
        return new RecordAuditCommand(entityType, entityId, action, previousValue, newValue, createdBy, null);
    }

    /**
     * FR-CAT-004: returns the audit of a removed record: only its previous values, without new values or
     * reason.
     */
    public static RecordAuditCommand forDeletedRecord(String entityType, String entityId, String action,
            Map<String, Object> previousValue, UUID createdBy) {
        return new RecordAuditCommand(entityType, entityId, action, previousValue, Map.of(), createdBy, null);
    }
}
