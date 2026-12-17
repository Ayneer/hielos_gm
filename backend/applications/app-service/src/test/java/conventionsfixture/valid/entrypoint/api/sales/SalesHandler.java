package conventionsfixture.valid.entrypoint.api.sales;

import conventionsfixture.valid.entrypoint.api.sales.request.RegisterSaleRequest;
import conventionsfixture.valid.entrypoint.api.sales.response.SaleResponse;
import conventionsfixture.valid.usecase.sales.registersale.RegisterSaleCommand;
import conventionsfixture.valid.usecase.sales.registersale.RegisterSaleUseCase;

/**
 * Sample handler.
 */
public class SalesHandler {

    private final RegisterSaleUseCase registerSaleUseCase;

    public SalesHandler(RegisterSaleUseCase registerSaleUseCase) {
        this.registerSaleUseCase = registerSaleUseCase;
    }

    SaleResponse register(RegisterSaleRequest request) {
        return new SaleResponse(registerSaleUseCase.execute(new RegisterSaleCommand(request.customerId())).saleId());
    }
}
