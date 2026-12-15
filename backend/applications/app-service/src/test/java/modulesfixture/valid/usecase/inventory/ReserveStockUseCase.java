package modulesfixture.valid.usecase.inventory;

import modulesfixture.valid.model.inventory.entity.Stock;
import modulesfixture.valid.model.inventory.gateways.repository.StockRepository;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

/**
 * Public API of the module inventory.
 */
@Transactional
public class ReserveStockUseCase {

    private final StockRepository stock;

    public ReserveStockUseCase(StockRepository stock) {
        this.stock = stock;
    }

    public Mono<Stock> execute(ReserveStockCommand command) {
        return stock.reserve(command.productId(), command.quantity());
    }
}
