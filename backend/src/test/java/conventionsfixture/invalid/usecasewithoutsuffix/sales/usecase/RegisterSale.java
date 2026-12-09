package conventionsfixture.invalid.usecasewithoutsuffix.sales.usecase;

import conventionsfixture.invalid.usecasewithoutsuffix.sales.port.in.RegisterSaleInPort;

/**
 * Use case without the UseCase suffix.
 */
public class RegisterSale implements RegisterSaleInPort {

    @Override
    public void execute() {
    }
}
