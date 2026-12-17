package conventionsfixture.invalid.referencewithoutsuffix.usecase.sales.registersale;

import conventionsfixture.invalid.referencewithoutsuffix.model.sales.gateways.repository.SaleRepository;

/**
 * A use case whose field holds a repository but does not end with Repository.
 */
public class RegisterSaleUseCase {

    private final SaleRepository sales;

    public RegisterSaleUseCase(SaleRepository sales) {
        this.sales = sales;
    }

    public String execute(String customerId) {
        return sales.save(customerId);
    }
}
