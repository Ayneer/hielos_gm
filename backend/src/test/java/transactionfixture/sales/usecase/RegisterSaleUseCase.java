package transactionfixture.sales.usecase;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;
import transactionfixture.finance.port.in.SettleSaleCommand;
import transactionfixture.finance.port.in.SettleSaleInPort;
import transactionfixture.sales.model.Sale;
import transactionfixture.sales.port.in.RegisterSaleCommand;
import transactionfixture.sales.port.in.RegisterSaleInPort;
import transactionfixture.sales.port.in.SaleResult;
import transactionfixture.sales.port.out.AuditLogPort;
import transactionfixture.sales.port.out.SaleCheckpointPort;
import transactionfixture.sales.port.out.SaleRepositoryPort;
import transactionfixture.sales.port.out.StockRepositoryPort;

/**
 * Stores the sale, takes the stock, asks the module finance for the cash and the balance through
 * its input port, completes the sale and writes the audit, all in one transaction.
 */
@Component
@Transactional
public class RegisterSaleUseCase implements RegisterSaleInPort {

    private final SaleRepositoryPort sales;
    private final StockRepositoryPort stock;
    private final AuditLogPort audit;
    private final SettleSaleInPort settleSale;
    private final SaleCheckpointPort checkpoint;

    public RegisterSaleUseCase(SaleRepositoryPort sales, StockRepositoryPort stock, AuditLogPort audit,
            SettleSaleInPort settleSale, SaleCheckpointPort checkpoint) {
        this.sales = sales;
        this.stock = stock;
        this.audit = audit;
        this.settleSale = settleSale;
        this.checkpoint = checkpoint;
    }

    @Override
    public Mono<SaleResult> execute(RegisterSaleCommand command) {
        return sales.create(Sale.pending())
                .flatMap(sale -> stock.take(command.productId(), command.quantity())
                        .then(settleSale.execute(new SettleSaleCommand(command.accountId(), command.amount())))
                        .flatMap(account -> checkpoint.reach(SaleCheckpointPort.AFTER_CASH_AND_INVENTORY)
                                .then(Mono.defer(() -> sales.save(sale.complete())))
                                .flatMap(completed -> audit.record(completed.id(), command.auditNote())
                                        .thenReturn(new SaleResult(completed.id(), completed.status().name(),
                                                account.balance())))));
    }
}
