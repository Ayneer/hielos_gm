package modulesfixture.valid.model.inventory.gateways.repository;

import modulesfixture.valid.model.inventory.entity.Stock;
import reactor.core.publisher.Mono;

/**
 * Gateways may return Reactor types.
 */
public interface StockRepository {

    Mono<Stock> reserve(String productId, int quantity);
}
