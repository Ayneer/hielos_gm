package modulesfixture.valid.model.sales.gateways;

import modulesfixture.valid.model.sales.Sale;
import reactor.core.publisher.Mono;

/**
 * Gateway of the module sales.
 */
public interface SaleRepository {

    Mono<Sale> save(Sale sale);
}
