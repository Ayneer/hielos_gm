package transactionrulesfixture.valid.entrypoint.api.sales;

import reactor.core.publisher.Mono;
import transactionrulesfixture.valid.usecase.sales.RegisterSaleUseCase;

/**
 * Returns the flow so that WebFlux subscribes to it.
 */
public class SalesHandler {

    private final RegisterSaleUseCase registerSale;

    public SalesHandler(RegisterSaleUseCase registerSale) {
        this.registerSale = registerSale;
    }

    public Mono<String> register(String code) {
        return registerSale.execute(code);
    }
}
