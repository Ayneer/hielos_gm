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

    private final StockRepository stockRepository;

    public ReserveStockUseCase(StockRepository stockRepository) {
        this.stockRepository = stockRepository;
    }

    public Mono<Stock> execute(ReserveStockCommand command) {
        return stockRepository.reserve(command.productId(), command.quantity());
    }
}
