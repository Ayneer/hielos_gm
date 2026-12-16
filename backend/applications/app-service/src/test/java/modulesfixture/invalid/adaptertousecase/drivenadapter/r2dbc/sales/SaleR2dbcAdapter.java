package modulesfixture.invalid.adaptertousecase.drivenadapter.r2dbc.sales;

import modulesfixture.invalid.adaptertousecase.model.sales.entity.Sale;
import modulesfixture.invalid.adaptertousecase.model.sales.gateways.repository.SaleRepository;
import modulesfixture.invalid.adaptertousecase.usecase.sales.RegisterSaleUseCase;

/**
 * An adapter that calls a use case.
 */
public class SaleR2dbcAdapter implements SaleRepository {

    private final RegisterSaleUseCase registerSaleUseCase;

    public SaleR2dbcAdapter(RegisterSaleUseCase registerSaleUseCase) {
        this.registerSaleUseCase = registerSaleUseCase;
    }

    @Override
    public Sale save(Sale sale) {
        return new Sale(registerSaleUseCase.execute(sale.id()));
    }
}
