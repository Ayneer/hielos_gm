package transactionfixture.sales.adapter.persistence;

import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import transactionfixture.sales.port.out.StockRepositoryPort;

/**
 * Stock with R2DBC. The table has a CHECK constraint, so the quantity can never become negative.
 */
@Component
public class StockR2dbcAdapter implements StockRepositoryPort {

    private final DatabaseClient client;

    public StockR2dbcAdapter(DatabaseClient client) {
        this.client = client;
    }

    @Override
    public Mono<Void> take(long productId, int quantity) {
        return client.sql("UPDATE sales_fixture.stock SET quantity = quantity - :quantity WHERE product_id = :product")
                .bind("quantity", quantity)
                .bind("product", productId)
                .then();
    }
}
