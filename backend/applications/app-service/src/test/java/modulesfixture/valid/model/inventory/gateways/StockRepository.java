package modulesfixture.valid.model.inventory.gateways;

import modulesfixture.valid.model.inventory.Stock;
import reactor.core.publisher.Mono;

/**
 * Gateways may return Reactor types.
 */
public interface StockRepository {

    Mono<Stock> reserve(String productId, int quantity);
}
