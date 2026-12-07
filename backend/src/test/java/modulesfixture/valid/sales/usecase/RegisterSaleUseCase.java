package modulesfixture.valid.sales.usecase;

import java.math.BigDecimal;
import modulesfixture.valid.inventory.port.in.ReserveStockCommand;
import modulesfixture.valid.inventory.port.in.ReserveStockPort;
import modulesfixture.valid.sales.model.Sale;
import modulesfixture.valid.sales.port.in.RegisterSaleCommand;
import modulesfixture.valid.sales.port.in.RegisterSalePort;
import modulesfixture.valid.sales.port.in.SaleResult;
import modulesfixture.valid.sales.port.out.SaleRepositoryPort;
import modulesfixture.valid.shared.Money;
import reactor.core.publisher.Mono;

/**
 * Uses another module only through its input port.
 */
public class RegisterSaleUseCase implements RegisterSalePort {

    private final ReserveStockPort reserveStock;
    private final SaleRepositoryPort repository;

    public RegisterSaleUseCase(ReserveStockPort reserveStock, SaleRepositoryPort repository) {
        this.reserveStock = reserveStock;
        this.repository = repository;
    }

    @Override
    public Mono<SaleResult> register(RegisterSaleCommand command) {
        Sale sale = new Sale(command.productCode(), command.quantity(), new Money(BigDecimal.ZERO));
        return reserveStock.reserve(new ReserveStockCommand(command.productCode(), command.quantity()))
                .flatMap(stock -> repository.save(sale)
                        .map(saved -> new SaleResult(saved.productCode(), stock.remaining())));
    }
}
