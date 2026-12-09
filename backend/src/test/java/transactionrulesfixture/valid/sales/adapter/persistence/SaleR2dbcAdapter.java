package transactionrulesfixture.valid.sales.adapter.persistence;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import transactionrulesfixture.valid.sales.model.Sale;
import transactionrulesfixture.valid.sales.port.out.SaleRepositoryPort;

/**
 * Joins the transaction of the caller and composes flows without subscribing.
 */
public class SaleR2dbcAdapter implements SaleRepositoryPort {

    @Override
    public Mono<Sale> save(Sale sale) {
        return Flux.just(sale).collectList().map(sales -> sale);
    }
}
