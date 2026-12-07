package conventionsfixture.valid.sales.usecase;

import conventionsfixture.valid.sales.port.in.RegisterSaleCommand;
import conventionsfixture.valid.sales.port.in.RegisterSalePort;
import conventionsfixture.valid.sales.port.in.SaleResult;

/**
 * Sample use case.
 */
public class RegisterSaleUseCase implements RegisterSalePort {

    @Override
    public SaleResult register(RegisterSaleCommand command) {
        return new SaleResult(command.customerId());
    }
}
