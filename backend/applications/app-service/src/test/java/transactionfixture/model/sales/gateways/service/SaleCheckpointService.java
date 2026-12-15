package transactionfixture.model.sales.gateways.service;

import reactor.core.publisher.Mono;

/**
 * Lets the tests fail, stop or slow down the flows of the module at a named step.
 */
public interface SaleCheckpointService {

    String AFTER_CASH_AND_INVENTORY = "sales.afterCashAndInventory";

    Mono<Void> reach(String step);
}
