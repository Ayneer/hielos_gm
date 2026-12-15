package idempotencyfixture.drivenadapter.r2dbc.sales;

import idempotencyfixture.model.sales.entity.Sale;
import idempotencyfixture.model.sales.gateways.repository.SaleRepository;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/**
 * Sample sales with R2DBC.
 */
@Component
public class SaleR2dbcAdapter implements SaleRepository {

    private final DatabaseClient client;

    public SaleR2dbcAdapter(DatabaseClient client) {
        this.client = client;
    }

    @Override
    public Mono<Sale> save(Sale sale) {
        return client.sql("INSERT INTO sales_idempotency_fixture.sale (organization_id, customer, amount, created_at)"
                        + " VALUES (:organizationId, :customer, :amount, :createdAt) RETURNING id")
                .bind("organizationId", sale.organizationId())
                .bind("customer", sale.customer())
                .bind("amount", sale.amount())
                .bind("createdAt", sale.createdAt())
                .map((row, metadata) -> row.get("id", Long.class))
                .one()
                .map(id -> new Sale(id, sale.organizationId(), sale.customer(), sale.amount(), sale.createdAt()));
    }
}
