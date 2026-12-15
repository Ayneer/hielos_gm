package transactionrulesfixture.valid.model.sales.gateways.repository;

import reactor.core.publisher.Mono;
import transactionrulesfixture.valid.model.sales.entity.Sale;

/**
 * Gateway of the sample use case.
 */
public interface SaleRepository {

    Mono<Sale> save(Sale sale);
}
