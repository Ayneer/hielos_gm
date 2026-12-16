package modulesfixture.valid.entrypoint.api.sales;

import modulesfixture.valid.entrypoint.api.shared.PathValues;
import modulesfixture.valid.model.inventory.entity.Stock;
import modulesfixture.valid.usecase.inventory.ReserveStockCommand;
import modulesfixture.valid.usecase.inventory.ReserveStockUseCase;
import modulesfixture.valid.usecase.sales.RegisterSaleCommand;
import modulesfixture.valid.usecase.sales.RegisterSaleUseCase;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;

/**
 * Calls the use cases of its own module and of other modules, and a helper shared by the handlers.
 */
public class SalesHandler {

    private final RegisterSaleUseCase registerSaleUseCase;
    private final ReserveStockUseCase reserveStockUseCase;

    public SalesHandler(RegisterSaleUseCase registerSaleUseCase, ReserveStockUseCase reserveStockUseCase) {
        this.registerSaleUseCase = registerSaleUseCase;
        this.reserveStockUseCase = reserveStockUseCase;
    }

    public Mono<ServerResponse> register(ServerRequest request) {
        return request.bodyToMono(RegisterSaleRequest.class)
                .flatMap(body -> registerSaleUseCase.execute(
                        new RegisterSaleCommand(body.productId(), body.quantity())))
                .flatMap(sale -> ServerResponse.ok().bodyValue(new SaleResponse(sale.saleId())));
    }

    public Mono<ServerResponse> reserve(ServerRequest request) {
        return reserveStockUseCase.execute(new ReserveStockCommand(PathValues.productId(request), 1))
                .map(Stock::productId)
                .flatMap(productId -> ServerResponse.ok().bodyValue(productId));
    }
}
