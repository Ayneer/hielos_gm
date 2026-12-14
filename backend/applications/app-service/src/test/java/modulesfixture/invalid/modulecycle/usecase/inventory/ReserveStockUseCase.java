package modulesfixture.invalid.modulecycle.usecase.inventory;

import modulesfixture.invalid.modulecycle.usecase.sales.RegisterSaleUseCase;

/**
 * Calls back the module sales.
 */
public class ReserveStockUseCase {

    private final RegisterSaleUseCase registerSale;

    public ReserveStockUseCase(RegisterSaleUseCase registerSale) {
        this.registerSale = registerSale;
    }

    public String execute(String code) {
        return code;
    }
}
