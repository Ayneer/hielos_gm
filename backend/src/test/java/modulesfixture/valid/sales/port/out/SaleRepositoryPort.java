package modulesfixture.valid.sales.port.out;

import modulesfixture.valid.sales.model.Sale;
import reactor.core.publisher.Mono;

public interface SaleRepositoryPort {

    Mono<Sale> save(Sale sale);
}
