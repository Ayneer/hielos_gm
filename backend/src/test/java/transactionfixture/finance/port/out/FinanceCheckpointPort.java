package transactionfixture.finance.port.out;

import reactor.core.publisher.Mono;

/**
 * Lets the tests fail, stop or slow down the flows of the module at a named step.
 */
public interface FinanceCheckpointPort {

    String AFTER_CASH = "finance.afterCash";
    String AFTER_LOCK = "finance.afterLock";

    Mono<Void> reach(String step);
}
