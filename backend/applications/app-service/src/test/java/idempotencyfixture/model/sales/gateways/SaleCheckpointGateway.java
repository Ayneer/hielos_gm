package idempotencyfixture.model.sales.gateways;

import reactor.core.publisher.Mono;

/**
 * Named steps of the sample flow, where the tests hold or break it.
 */
public interface SaleCheckpointGateway {

    /** Step after the sale is saved, before the transaction is confirmed. */
    String SALE_SAVED = "sale-saved";

    Mono<Void> check(String step);
}
