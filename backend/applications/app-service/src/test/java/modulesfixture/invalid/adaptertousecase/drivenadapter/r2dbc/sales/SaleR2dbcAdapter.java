package modulesfixture.invalid.adaptertousecase.drivenadapter.r2dbc.sales;

import modulesfixture.invalid.adaptertousecase.model.sales.entity.Sale;
import modulesfixture.invalid.adaptertousecase.model.sales.gateways.repository.SaleRepository;
import modulesfixture.invalid.adaptertousecase.usecase.sales.RegisterSaleUseCase;

/**
 * An adapter that calls a use case.
 */
public class SaleR2dbcAdapter implements SaleRepository {

    private final RegisterSaleUseCase registerSale;

    public SaleR2dbcAdapter(RegisterSaleUseCase registerSale) {
        this.registerSale = registerSale;
    }

    @Override
    public Sale save(Sale sale) {
        return new Sale(registerSale.execute(sale.id()));
    }
}
