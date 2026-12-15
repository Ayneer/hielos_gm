package transactionfixture.drivenadapter.r2dbc.sales;

import org.springframework.data.r2dbc.core.R2dbcEntityTemplate;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import transactionfixture.model.sales.entity.Sale;
import transactionfixture.model.sales.enums.SaleStatus;
import transactionfixture.model.sales.gateways.repository.SaleRepository;

/**
 * Sales with R2DBC; the column {@code version} protects the state from lost updates.
 */
@Component
public class SaleR2dbcAdapter implements SaleRepository {

    private final R2dbcEntityTemplate template;

    public SaleR2dbcAdapter(R2dbcEntityTemplate template) {
        this.template = template;
    }

    @Override
    public Mono<Sale> create(Sale sale) {
        return template.insert(new SaleRow(null, sale.status().name(), null)).map(SaleR2dbcAdapter::toSale);
    }

    @Override
    public Mono<Sale> save(Sale sale) {
        return template.update(new SaleRow(sale.id(), sale.status().name(), sale.version()))
                .map(SaleR2dbcAdapter::toSale);
    }

    private static Sale toSale(SaleRow row) {
        return new Sale(row.id(), SaleStatus.valueOf(row.status()), row.version());
    }
}
