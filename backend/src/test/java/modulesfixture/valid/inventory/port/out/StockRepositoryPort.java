package modulesfixture.valid.inventory.port.out;

import modulesfixture.valid.inventory.model.Stock;
import reactor.core.publisher.Mono;

public interface StockRepositoryPort {

    Mono<Stock> findByProductCode(String productCode);
}
