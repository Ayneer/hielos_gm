package modulesfixture.invalid.usecasetoadapter.usecase.sales;

import modulesfixture.invalid.usecasetoadapter.drivenadapter.r2dbc.sales.SaleR2dbcAdapter;

/**
 * Uses the adapter instead of the gateway.
 */
public class RegisterSaleUseCase {

    private final SaleR2dbcAdapter sales;

    public RegisterSaleUseCase(SaleR2dbcAdapter sales) {
        this.sales = sales;
    }

    public String execute(String code) {
        return code;
    }
}
