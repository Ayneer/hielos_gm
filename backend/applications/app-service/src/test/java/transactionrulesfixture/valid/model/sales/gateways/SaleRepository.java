package transactionrulesfixture.valid.model.sales.gateways;

import reactor.core.publisher.Mono;
import transactionrulesfixture.valid.model.sales.Sale;

/**
 * Gateway of the sample use case.
 */
public interface SaleRepository {

    Mono<Sale> save(Sale sale);
}
