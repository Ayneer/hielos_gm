package conventionsfixture.valid.usecase.sales.registersale;

import conventionsfixture.valid.model.sales.entity.Sale;
import conventionsfixture.valid.model.sales.gateways.service.ReceiptService;
import conventionsfixture.valid.model.sales.gateways.repository.SaleRepository;

/**
 * Sample use case: a single public method named execute.
 */
public class RegisterSaleUseCase {

    private final SaleRepository salesRepository;
    private final ReceiptService receiptsService;

    public RegisterSaleUseCase(SaleRepository salesRepository, ReceiptService receiptsService) {
        this.salesRepository = salesRepository;
        this.receiptsService = receiptsService;
    }

    public SaleResult execute(RegisterSaleCommand command) {
        Sale sale = salesRepository.save(new Sale(command.customerId()));
        receiptsService.send(sale);
        return toResult(sale);
    }

    private static SaleResult toResult(Sale sale) {
        return new SaleResult(sale.id());
    }
}
