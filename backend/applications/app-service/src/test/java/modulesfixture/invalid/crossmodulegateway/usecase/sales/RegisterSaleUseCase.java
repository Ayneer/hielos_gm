package modulesfixture.invalid.crossmodulegateway.usecase.sales;

import modulesfixture.invalid.crossmodulegateway.model.inventory.gateways.repository.StockRepository;

/**
 * Uses the gateway of another module instead of its use case.
 */
public class RegisterSaleUseCase {

    private final StockRepository stockRepository;

    public RegisterSaleUseCase(StockRepository stockRepository) {
        this.stockRepository = stockRepository;
    }

    public String execute(String code) {
        return code;
    }
}
