package transactionfixture.finance.port.out;

import java.math.BigDecimal;
import reactor.core.publisher.Mono;

/**
 * Records money that enters (positive) or leaves (negative) an account.
 */
public interface CashMovementRepositoryPort {

    Mono<Void> record(long accountId, BigDecimal amount);
}
