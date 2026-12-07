package modulesfixture.valid.sales.adapter.persistence;

import modulesfixture.valid.sales.model.Sale;
import modulesfixture.valid.sales.port.out.SaleRepositoryPort;
import reactor.core.publisher.Mono;

public class SaleR2dbcAdapter implements SaleRepositoryPort {

    @Override
    public Mono<Sale> save(Sale sale) {
        SaleRow row = new SaleRow(sale.productCode(), sale.quantity());
        return Mono.just(sale).filter(saved -> row.quantity() == saved.quantity());
    }
}
