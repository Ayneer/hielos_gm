package modulesfixture.valid.inventory.usecase;

import modulesfixture.valid.inventory.port.in.ReserveStockCommand;
import modulesfixture.valid.inventory.port.in.ReserveStockInPort;
import modulesfixture.valid.inventory.port.in.StockResult;
import modulesfixture.valid.inventory.port.out.StockRepositoryPort;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/**
 * Spring stereotypes are allowed in use cases; only WebFlux and R2DBC are not.
 */
@Component
public class ReserveStockUseCase implements ReserveStockInPort {

    private final StockRepositoryPort repository;

    public ReserveStockUseCase(StockRepositoryPort repository) {
        this.repository = repository;
    }

    @Override
    public Mono<StockResult> execute(ReserveStockCommand command) {
        return repository.findByProductCode(command.productCode())
                .map(stock -> stock.reserve(command.quantity()))
                .map(stock -> new StockResult(stock.productCode(), stock.quantity()));
    }
}
