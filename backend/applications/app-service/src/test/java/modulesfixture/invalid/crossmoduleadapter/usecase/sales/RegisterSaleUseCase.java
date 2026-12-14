package modulesfixture.invalid.crossmoduleadapter.usecase.sales;

import modulesfixture.invalid.crossmoduleadapter.drivenadapter.r2dbc.inventory.StockR2dbcAdapter;

/**
 * Uses the adapter of another module.
 */
public class RegisterSaleUseCase {

    private final StockR2dbcAdapter stock;

    public RegisterSaleUseCase(StockR2dbcAdapter stock) {
        this.stock = stock;
    }

    public String execute(String code) {
        return code;
    }
}
