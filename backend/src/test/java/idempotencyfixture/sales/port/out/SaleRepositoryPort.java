package idempotencyfixture.sales.port.out;

import idempotencyfixture.sales.model.Sale;
import reactor.core.publisher.Mono;

/**
 * Sample sales.
 */
public interface SaleRepositoryPort {

    /** Saves a new sale and returns it with its id. */
    Mono<Sale> save(Sale sale);
}
