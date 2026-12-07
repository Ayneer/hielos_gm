package modulesfixture.invalid.modulecycle.sales.usecase;

import modulesfixture.invalid.modulecycle.inventory.port.in.ReserveStockPort;
import modulesfixture.invalid.modulecycle.sales.port.in.RegisterSalePort;

public class RegisterSaleUseCase implements RegisterSalePort {

    private final ReserveStockPort reserveStock;

    public RegisterSaleUseCase(ReserveStockPort reserveStock) {
        this.reserveStock = reserveStock;
    }

    @Override
    public int register() {
        return reserveStock.reserve();
    }
}
