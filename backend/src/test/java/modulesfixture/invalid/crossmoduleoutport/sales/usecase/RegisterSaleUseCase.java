package modulesfixture.invalid.crossmoduleoutport.sales.usecase;

import modulesfixture.invalid.crossmoduleoutport.inventory.port.out.StockRepositoryPort;
import modulesfixture.invalid.crossmoduleoutport.sales.port.in.RegisterSaleInPort;

/**
 * Uses an output port of another module.
 */
public class RegisterSaleUseCase implements RegisterSaleInPort {

    private final StockRepositoryPort stock;

    public RegisterSaleUseCase(StockRepositoryPort stock) {
        this.stock = stock;
    }

    @Override
    public int execute() {
        return stock.count();
    }
}
