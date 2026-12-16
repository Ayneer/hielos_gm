package modulesfixture.invalid.modulecycle.usecase.sales;

import modulesfixture.invalid.modulecycle.usecase.inventory.ReserveStockUseCase;

/**
 * Calls the module inventory, which calls back the module sales.
 */
public class RegisterSaleUseCase {

    private final ReserveStockUseCase reserveStockUseCase;

    public RegisterSaleUseCase(ReserveStockUseCase reserveStockUseCase) {
        this.reserveStockUseCase = reserveStockUseCase;
    }

    public String execute(String code) {
        return code;
    }
}
