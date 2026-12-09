package idempotencyfixture.sales.port.in;

import reactor.core.publisher.Mono;

/**
 * Registers a sample sale once per idempotency key.
 */
public interface RegisterSaleInPort {

    Mono<SaleResult> execute(RegisterSaleCommand command);
}
