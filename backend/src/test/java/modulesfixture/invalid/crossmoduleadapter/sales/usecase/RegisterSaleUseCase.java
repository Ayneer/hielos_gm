package modulesfixture.invalid.crossmoduleadapter.sales.usecase;

import modulesfixture.invalid.crossmoduleadapter.inventory.adapter.persistence.StockR2dbcAdapter;
import modulesfixture.invalid.crossmoduleadapter.sales.port.in.RegisterSaleInPort;

/**
 * Uses the adapter of another module.
 */
public class RegisterSaleUseCase implements RegisterSaleInPort {

    @Override
    public int execute() {
        return new StockR2dbcAdapter().count();
    }
}
