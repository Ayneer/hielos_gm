package modulesfixture.valid.model.sales.gateways.repository;

import modulesfixture.valid.model.sales.entity.Sale;
import reactor.core.publisher.Mono;

/**
 * Gateway of the module sales.
 */
public interface SaleRepository {

    Mono<Sale> save(Sale sale);
}
