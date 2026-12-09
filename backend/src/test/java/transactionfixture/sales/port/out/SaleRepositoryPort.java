package transactionfixture.sales.port.out;

import reactor.core.publisher.Mono;
import transactionfixture.sales.model.Sale;

/**
 * Stores sales.
 */
public interface SaleRepositoryPort {

    /** Stores a new sale; the result has its identifier. */
    Mono<Sale> create(Sale sale);

    /** Saves a stored sale if its version is still the stored one. */
    Mono<Sale> save(Sale sale);
}
