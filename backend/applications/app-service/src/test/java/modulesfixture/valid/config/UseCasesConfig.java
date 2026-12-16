package modulesfixture.valid.config;

import modulesfixture.valid.drivenadapter.r2dbc.sales.SaleR2dbcAdapter;
import modulesfixture.valid.usecase.inventory.ReserveStockUseCase;
import modulesfixture.valid.usecase.sales.RegisterSaleUseCase;

/**
 * The configuration of the application may use every layer.
 */
public class UseCasesConfig {

    RegisterSaleUseCase registerSale(ReserveStockUseCase reserveStockUseCase, SaleR2dbcAdapter salesAdapter) {
        return new RegisterSaleUseCase(reserveStockUseCase, salesAdapter);
    }
}
