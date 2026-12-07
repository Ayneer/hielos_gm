package modulesfixture.valid.sales.port.in;

import reactor.core.publisher.Mono;

public interface RegisterSalePort {

    Mono<SaleResult> register(RegisterSaleCommand command);
}
