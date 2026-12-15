package auditfixture.model.finance.gateways.service;

import reactor.core.publisher.Mono;

/**
 * The last step of the sample correction, where the tests break it.
 */
public interface PaymentCheckpointService {

    /** Runs after the event is saved, before the transaction is confirmed. */
    Mono<Void> afterAudit();
}
