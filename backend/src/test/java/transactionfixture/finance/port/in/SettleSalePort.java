package transactionfixture.finance.port.in;

import reactor.core.publisher.Mono;

/**
 * Public API of the module finance used by the module sales: records the money of a sale.
 */
public interface SettleSalePort {

    Mono<AccountResult> settle(SettleSaleCommand command);
}
