package transactionfixture.model.sales.gateways.repository;

import reactor.core.publisher.Mono;
import transactionfixture.model.sales.entity.Sale;

/**
 * Stores sales.
 */
public interface SaleRepository {

    /** Stores a new sale; the result has its identifier. */
    Mono<Sale> create(Sale sale);

    /** Saves a stored sale if its version is still the stored one. */
    Mono<Sale> save(Sale sale);
}
