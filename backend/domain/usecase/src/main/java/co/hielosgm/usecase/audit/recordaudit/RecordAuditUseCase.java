package co.hielosgm.usecase.audit.recordaudit;

import co.hielosgm.model.audit.entity.AuditEntry;
import co.hielosgm.model.audit.gateways.repository.AuditLogRepository;
import java.time.Clock;
import java.time.Instant;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

/**
 * NFR-SEC-004: records an action in the audit log.
 *
 * <p>Call it from the use case of the action, inside its transaction, after the changes: the action
 * and its event are confirmed together or not at all. The event gets the date of the injected clock;
 * the database gives it its id. An invalid event, or an error of the log, fails the action too.
 */
@Transactional
public class RecordAuditUseCase {

    private final AuditLogRepository auditLogRepository;
    private final Clock clock;

    public RecordAuditUseCase(AuditLogRepository auditLogRepository, Clock clock) {
        this.auditLogRepository = auditLogRepository;
        this.clock = clock;
    }

    /**
     * Adds one event for the action to the audit log.
     *
     * @param command the record, the action, the changed fields, the actor and the reason
     * @return completes when the event is saved; fails with {@link IllegalArgumentException} when the
     *     event is invalid
     */
    public Mono<Void> execute(RecordAuditCommand command) {
        return Mono.fromSupplier(() -> new AuditEntry(command.entityType(), command.entityId(),
                        command.action(), command.previousValue(), command.newValue(), command.createdBy(),
                        Instant.now(clock), command.reason()))
                .flatMap(auditLogRepository::append);
    }
}
