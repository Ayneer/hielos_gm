package modulesfixture.valid.sales.usecase;

import java.math.BigDecimal;
import modulesfixture.valid.inventory.port.in.ReserveStockCommand;
import modulesfixture.valid.inventory.port.in.ReserveStockInPort;
import modulesfixture.valid.sales.model.Sale;
import modulesfixture.valid.sales.port.in.RegisterSaleCommand;
import modulesfixture.valid.sales.port.in.RegisterSaleInPort;
import modulesfixture.valid.sales.port.in.SaleResult;
import modulesfixture.valid.sales.port.out.SaleRepositoryPort;
import modulesfixture.valid.shared.Money;
import reactor.core.publisher.Mono;

/**
 * Uses another module only through its input port.
 */
public class RegisterSaleUseCase implements RegisterSaleInPort {

    private final ReserveStockInPort reserveStock;
    private final SaleRepositoryPort repository;

    public RegisterSaleUseCase(ReserveStockInPort reserveStock, SaleRepositoryPort repository) {
        this.reserveStock = reserveStock;
        this.repository = repository;
    }

    @Override
    public Mono<SaleResult> execute(RegisterSaleCommand command) {
        Sale sale = new Sale(command.productCode(), command.quantity(), new Money(BigDecimal.ZERO));
        return reserveStock.execute(new ReserveStockCommand(command.productCode(), command.quantity()))
                .flatMap(stock -> repository.save(sale)
                        .map(saved -> new SaleResult(saved.productCode(), stock.remaining())));
    }
}
