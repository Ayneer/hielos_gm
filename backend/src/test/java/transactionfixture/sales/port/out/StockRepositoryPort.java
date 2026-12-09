package transactionfixture.sales.port.out;

import reactor.core.publisher.Mono;

/**
 * Inventory of the sample products.
 */
public interface StockRepositoryPort {

    /** Takes the quantity out of the stock of the product. */
    Mono<Void> take(long productId, int quantity);
}
