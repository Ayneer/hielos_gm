package conventionsfixture.valid.entrypoint.api.sales;

import conventionsfixture.valid.usecase.sales.RegisterSaleCommand;
import conventionsfixture.valid.usecase.sales.RegisterSaleUseCase;

/**
 * Sample handler.
 */
public class SalesHandler {

    private final RegisterSaleUseCase registerSale;

    public SalesHandler(RegisterSaleUseCase registerSale) {
        this.registerSale = registerSale;
    }

    SaleResponse register(RegisterSaleRequest request) {
        return new SaleResponse(registerSale.execute(new RegisterSaleCommand(request.customerId())).saleId());
    }
}
