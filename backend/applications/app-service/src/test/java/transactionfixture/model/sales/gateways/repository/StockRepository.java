package transactionfixture.model.sales.gateways.repository;

import reactor.core.publisher.Mono;

/**
 * Inventory of the sample products.
 */
public interface StockRepository {

    /** Takes the quantity out of the stock of the product. */
    Mono<Void> take(long productId, int quantity);
}
