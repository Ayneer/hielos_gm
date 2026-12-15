package modulesfixture.valid.usecase.sales;

import modulesfixture.valid.model.inventory.entity.Stock;
import modulesfixture.valid.model.sales.entity.Sale;
import modulesfixture.valid.model.sales.gateways.repository.SaleRepository;
import modulesfixture.valid.usecase.inventory.ReserveStockCommand;
import modulesfixture.valid.usecase.inventory.ReserveStockUseCase;
import modulesfixture.valid.usecase.shared.Quantities;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

/**
 * Uses the public use case of the module inventory and reads the entity it returns, and a helper
 * shared by the use cases.
 */
@Transactional
public class RegisterSaleUseCase {

    private final ReserveStockUseCase reserveStock;
    private final SaleRepository sales;

    public RegisterSaleUseCase(ReserveStockUseCase reserveStock, SaleRepository sales) {
        this.reserveStock = reserveStock;
        this.sales = sales;
    }

    public Mono<SaleResult> execute(RegisterSaleCommand command) {
        return reserveStock.execute(new ReserveStockCommand(command.productId(),
                        Quantities.atLeastOne(command.quantity())))
                .flatMap((Stock stock) -> sales.save(new Sale(stock.productId(), stock.unitCost())))
                .map(sale -> new SaleResult(sale.id(), sale.total()));
    }
}
