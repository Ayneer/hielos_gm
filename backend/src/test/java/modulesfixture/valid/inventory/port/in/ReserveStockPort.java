package modulesfixture.valid.inventory.port.in;

import reactor.core.publisher.Mono;

public interface ReserveStockPort {

    Mono<StockResult> reserve(ReserveStockCommand command);
}
