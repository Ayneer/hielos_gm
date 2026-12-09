package transactionfixture.sales.port.in;

import reactor.core.publisher.Mono;

/**
 * Registers a sample sale: inventory, cash, balance, state and audit in one transaction.
 */
public interface RegisterSalePort {

    Mono<SaleResult> register(RegisterSaleCommand command);
}
