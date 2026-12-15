package transactionfixture.model.finance.gateways.repository;

import java.math.BigDecimal;
import reactor.core.publisher.Mono;

/**
 * Records money that enters (positive) or leaves (negative) an account.
 */
public interface CashMovementRepository {

    Mono<Void> record(long accountId, BigDecimal amount);
}
