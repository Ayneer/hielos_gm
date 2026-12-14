package conventionsfixture.valid.usecase.sales;

import conventionsfixture.valid.model.sales.Sale;
import conventionsfixture.valid.model.sales.gateways.ReceiptGateway;
import conventionsfixture.valid.model.sales.gateways.SaleRepository;

/**
 * Sample use case: a single public method named execute.
 */
public class RegisterSaleUseCase {

    private final SaleRepository sales;
    private final ReceiptGateway receipts;

    public RegisterSaleUseCase(SaleRepository sales, ReceiptGateway receipts) {
        this.sales = sales;
        this.receipts = receipts;
    }

    public SaleResult execute(RegisterSaleCommand command) {
        Sale sale = sales.save(new Sale(command.customerId()));
        receipts.send(sale);
        return toResult(sale);
    }

    private static SaleResult toResult(Sale sale) {
        return new SaleResult(sale.id());
    }
}
