package transactionrulesfixture.valid.sales.port.out;

import reactor.core.publisher.Mono;
import transactionrulesfixture.valid.sales.model.Sale;

/**
 * Output port of the sample use case.
 */
public interface SaleRepositoryPort {

    Mono<Sale> save(Sale sale);
}
