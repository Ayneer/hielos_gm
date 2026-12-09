package modulesfixture.valid.inventory.port.in;

import reactor.core.publisher.Mono;

public interface ReserveStockInPort {

    Mono<StockResult> execute(ReserveStockCommand command);
}
