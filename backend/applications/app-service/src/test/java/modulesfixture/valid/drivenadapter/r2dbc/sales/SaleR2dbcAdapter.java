package modulesfixture.valid.drivenadapter.r2dbc.sales;

import modulesfixture.valid.model.sales.entity.Sale;
import modulesfixture.valid.model.sales.gateways.repository.SaleRepository;
import modulesfixture.valid.model.shared.value.MoneyValue;
import org.springframework.r2dbc.core.DatabaseClient;
import reactor.core.publisher.Mono;

/**
 * Implements the gateway of its own module with R2DBC.
 */
public class SaleR2dbcAdapter implements SaleRepository {

    private final DatabaseClient client;

    public SaleR2dbcAdapter(DatabaseClient client) {
        this.client = client;
    }

    @Override
    public Mono<Sale> save(Sale sale) {
        SaleRow row = new SaleRow(sale.id(), sale.total().amount());
        return client.sql("INSERT INTO sale VALUES (:id)").bind("id", row.id()).then()
                .thenReturn(new Sale(row.id(), new MoneyValue(row.total())));
    }
}
