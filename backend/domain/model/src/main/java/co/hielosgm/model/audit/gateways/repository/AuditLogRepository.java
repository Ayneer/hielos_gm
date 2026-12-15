package co.hielosgm.model.audit.gateways.repository;

import co.hielosgm.model.audit.entity.AuditEntry;
import reactor.core.publisher.Mono;

/**
 * NFR-SEC-004: the audit log. It only receives new events: it has no method to edit or delete them.
 */
public interface AuditLogRepository {

    /**
     * Adds the event to the log, in the transaction of the action that it records.
     */
    Mono<Void> append(AuditEntry entry);
}
