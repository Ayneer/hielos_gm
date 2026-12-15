package transactionrulesfixture.valid.drivenadapter.r2dbc.sales;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import transactionrulesfixture.valid.model.sales.entity.Sale;
import transactionrulesfixture.valid.model.sales.gateways.repository.SaleRepository;

/**
 * Joins the transaction of the caller and composes flows without subscribing.
 */
public class SaleR2dbcAdapter implements SaleRepository {

    @Override
    public Mono<Sale> save(Sale sale) {
        return Flux.just(sale).collectList().map(sales -> sale);
    }
}
