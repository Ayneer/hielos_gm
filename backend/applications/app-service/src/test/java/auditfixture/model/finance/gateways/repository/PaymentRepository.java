package auditfixture.model.finance.gateways.repository;

import java.math.BigDecimal;
import reactor.core.publisher.Mono;

/**
 * Sample payments.
 */
public interface PaymentRepository {

    Mono<BigDecimal> findAmount(long paymentId);

    Mono<Void> updateAmount(long paymentId, BigDecimal amount);
}
