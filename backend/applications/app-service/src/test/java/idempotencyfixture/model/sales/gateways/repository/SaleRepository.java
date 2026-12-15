package idempotencyfixture.model.sales.gateways.repository;

import idempotencyfixture.model.sales.entity.Sale;
import reactor.core.publisher.Mono;

/**
 * Sample sales.
 */
public interface SaleRepository {

    /** Saves a new sale and returns it with its id. */
    Mono<Sale> save(Sale sale);
}
