package modulesfixture.valid.sales.port.in;

import reactor.core.publisher.Mono;

public interface RegisterSaleInPort {

    Mono<SaleResult> execute(RegisterSaleCommand command);
}
