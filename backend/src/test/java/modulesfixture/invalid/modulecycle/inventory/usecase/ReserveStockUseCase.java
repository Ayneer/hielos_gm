package modulesfixture.invalid.modulecycle.inventory.usecase;

import modulesfixture.invalid.modulecycle.inventory.port.in.ReserveStockInPort;
import modulesfixture.invalid.modulecycle.sales.port.in.RegisterSaleInPort;

/**
 * Calls back the module that calls it, which closes a cycle.
 */
public class ReserveStockUseCase implements ReserveStockInPort {

    private final RegisterSaleInPort registerSale;

    public ReserveStockUseCase(RegisterSaleInPort registerSale) {
        this.registerSale = registerSale;
    }

    @Override
    public int execute() {
        return registerSale.execute();
    }
}
