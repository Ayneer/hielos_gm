package modulesfixture.invalid.crossmoduleadapter.usecase.sales;

import modulesfixture.invalid.crossmoduleadapter.drivenadapter.r2dbc.inventory.StockR2dbcAdapter;

/**
 * Uses the adapter of another module.
 */
public class RegisterSaleUseCase {

    private final StockR2dbcAdapter stockAdapter;

    public RegisterSaleUseCase(StockR2dbcAdapter stockAdapter) {
        this.stockAdapter = stockAdapter;
    }

    public String execute(String code) {
        return code;
    }
}
