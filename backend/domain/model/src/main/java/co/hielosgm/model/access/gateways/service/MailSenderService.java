package co.hielosgm.model.access.gateways.service;

import co.hielosgm.model.access.value.MailMessageValue;
import reactor.core.publisher.Mono;

/**
 * FR-ACC-009: delivers emails to the users. The environment decides how (ADR-001, section 6): in
 * {@code dev} and {@code qa} the email is only written to the log.
 */
public interface MailSenderService {

    /**
     * Delivers the email; fails if it cannot be delivered.
     */
    Mono<Void> send(MailMessageValue message);
}
