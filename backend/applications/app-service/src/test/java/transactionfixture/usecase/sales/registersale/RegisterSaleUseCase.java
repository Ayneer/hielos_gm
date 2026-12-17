package transactionfixture.usecase.sales.registersale;

import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;
import transactionfixture.model.sales.entity.Sale;
import transactionfixture.model.sales.gateways.service.AuditLogService;
import transactionfixture.model.sales.gateways.service.SaleCheckpointService;
import transactionfixture.model.sales.gateways.repository.SaleRepository;
import transactionfixture.model.sales.gateways.repository.StockRepository;
import transactionfixture.usecase.finance.settlesale.SettleSaleCommand;
import transactionfixture.usecase.finance.settlesale.SettleSaleUseCase;

/**
 * Stores the sale, takes the stock, asks the module finance for the cash and the balance through
 * its public use case, completes the sale and writes the audit, all in one transaction.
 */
@Transactional
public class RegisterSaleUseCase {

    private final SaleRepository salesRepository;
    private final StockRepository stockRepository;
    private final AuditLogService auditService;
    private final SettleSaleUseCase settleSaleUseCase;
    private final SaleCheckpointService checkpointService;

    public RegisterSaleUseCase(SaleRepository salesRepository, StockRepository stockRepository,
            AuditLogService auditService, SettleSaleUseCase settleSaleUseCase,
            SaleCheckpointService checkpointService) {
        this.salesRepository = salesRepository;
        this.stockRepository = stockRepository;
        this.auditService = auditService;
        this.settleSaleUseCase = settleSaleUseCase;
        this.checkpointService = checkpointService;
    }

    public Mono<SaleResult> execute(RegisterSaleCommand command) {
        return salesRepository.create(Sale.pending())
                .flatMap(sale -> stockRepository.take(command.productId(), command.quantity())
                        .then(settleSaleUseCase.execute(new SettleSaleCommand(command.accountId(), command.amount())))
                        .flatMap(account -> checkpointService.reach(SaleCheckpointService.AFTER_CASH_AND_INVENTORY)
                                .then(Mono.defer(() -> salesRepository.save(sale.complete())))
                                .flatMap(completed -> auditService.record(completed.id(), command.auditNote())
                                        .thenReturn(new SaleResult(completed.id(), completed.status().name(),
                                                account.balance())))));
    }
}
