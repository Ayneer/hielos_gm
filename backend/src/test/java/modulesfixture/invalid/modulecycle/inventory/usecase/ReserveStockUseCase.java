package modulesfixture.invalid.modulecycle.inventory.usecase;

import modulesfixture.invalid.modulecycle.inventory.port.in.ReserveStockPort;
import modulesfixture.invalid.modulecycle.sales.port.in.RegisterSalePort;

/**
 * Calls back the module that calls it, which closes a cycle.
 */
public class ReserveStockUseCase implements ReserveStockPort {

    private final RegisterSalePort registerSale;

    public ReserveStockUseCase(RegisterSalePort registerSale) {
        this.registerSale = registerSale;
    }

    @Override
    public int reserve() {
        return registerSale.register();
    }
}
