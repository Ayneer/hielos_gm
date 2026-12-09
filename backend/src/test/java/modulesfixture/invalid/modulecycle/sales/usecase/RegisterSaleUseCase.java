package modulesfixture.invalid.modulecycle.sales.usecase;

import modulesfixture.invalid.modulecycle.inventory.port.in.ReserveStockInPort;
import modulesfixture.invalid.modulecycle.sales.port.in.RegisterSaleInPort;

public class RegisterSaleUseCase implements RegisterSaleInPort {

    private final ReserveStockInPort reserveStock;

    public RegisterSaleUseCase(ReserveStockInPort reserveStock) {
        this.reserveStock = reserveStock;
    }

    @Override
    public int execute() {
        return reserveStock.execute();
    }
}
