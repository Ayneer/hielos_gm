package modulesfixture.invalid.modulecycle.usecase.inventory;

import modulesfixture.invalid.modulecycle.usecase.sales.RegisterSaleUseCase;

/**
 * Calls back the module sales.
 */
public class ReserveStockUseCase {

    private final RegisterSaleUseCase registerSaleUseCase;

    public ReserveStockUseCase(RegisterSaleUseCase registerSaleUseCase) {
        this.registerSaleUseCase = registerSaleUseCase;
    }

    public String execute(String code) {
        return code;
    }
}
