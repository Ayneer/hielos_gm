package transactionfixture.usecase.sales;

import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;
import transactionfixture.model.sales.entity.Sale;
import transactionfixture.model.sales.gateways.service.AuditLogService;
import transactionfixture.model.sales.gateways.service.SaleCheckpointService;
import transactionfixture.model.sales.gateways.repository.SaleRepository;
import transactionfixture.model.sales.gateways.repository.StockRepository;
import transactionfixture.usecase.finance.SettleSaleCommand;
import transactionfixture.usecase.finance.SettleSaleUseCase;

/**
 * Stores the sale, takes the stock, asks the module finance for the cash and the balance through
 * its public use case, completes the sale and writes the audit, all in one transaction.
 */
@Transactional
public class RegisterSaleUseCase {

    private final SaleRepository sales;
    private final StockRepository stock;
    private final AuditLogService audit;
    private final SettleSaleUseCase settleSale;
    private final SaleCheckpointService checkpoint;

    public RegisterSaleUseCase(SaleRepository sales, StockRepository stock, AuditLogService audit,
            SettleSaleUseCase settleSale, SaleCheckpointService checkpoint) {
        this.sales = sales;
        this.stock = stock;
        this.audit = audit;
        this.settleSale = settleSale;
        this.checkpoint = checkpoint;
    }

    public Mono<SaleResult> execute(RegisterSaleCommand command) {
        return sales.create(Sale.pending())
                .flatMap(sale -> stock.take(command.productId(), command.quantity())
                        .then(settleSale.execute(new SettleSaleCommand(command.accountId(), command.amount())))
                        .flatMap(account -> checkpoint.reach(SaleCheckpointService.AFTER_CASH_AND_INVENTORY)
                                .then(Mono.defer(() -> sales.save(sale.complete())))
                                .flatMap(completed -> audit.record(completed.id(), command.auditNote())
                                        .thenReturn(new SaleResult(completed.id(), completed.status().name(),
                                                account.balance())))));
    }
}
