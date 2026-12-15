package auditfixture.drivenadapter.checkpoint.finance;

import auditfixture.model.finance.gateways.service.PaymentCheckpointService;
import java.util.concurrent.atomic.AtomicBoolean;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/**
 * Breaks the sample correction after its event is saved, when a test asks for it.
 */
@Component
public class PaymentCheckpointAdapter implements PaymentCheckpointService {

    private final AtomicBoolean fail = new AtomicBoolean();

    /** Makes the next correction fail after its audit event. */
    public void failNextAfterAudit() {
        fail.set(true);
    }

    @Override
    public Mono<Void> afterAudit() {
        return Mono.defer(() -> fail.getAndSet(false)
                ? Mono.error(new IllegalStateException("failure after the audit event"))
                : Mono.empty());
    }
}
