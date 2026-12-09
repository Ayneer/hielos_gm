package transactionfixture.sales.port.in;

import reactor.core.publisher.Mono;

/**
 * Registers a sample sale: inventory, cash, balance, state and audit in one transaction.
 */
public interface RegisterSaleInPort {

    Mono<SaleResult> execute(RegisterSaleCommand command);
}
