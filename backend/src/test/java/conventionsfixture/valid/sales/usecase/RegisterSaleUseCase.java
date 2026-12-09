package conventionsfixture.valid.sales.usecase;

import conventionsfixture.valid.sales.port.in.RegisterSaleCommand;
import conventionsfixture.valid.sales.port.in.RegisterSaleInPort;
import conventionsfixture.valid.sales.port.in.SaleResult;

/**
 * Sample use case.
 */
public class RegisterSaleUseCase implements RegisterSaleInPort {

    @Override
    public SaleResult execute(RegisterSaleCommand command) {
        return new SaleResult(command.customerId());
    }
}
