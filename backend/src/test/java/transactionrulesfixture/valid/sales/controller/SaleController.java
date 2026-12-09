package transactionrulesfixture.valid.sales.controller;

import reactor.core.publisher.Mono;
import transactionrulesfixture.valid.sales.port.in.RegisterSaleInPort;

/**
 * Returns the flow so that WebFlux subscribes to it.
 */
public class SaleController {

    private final RegisterSaleInPort registerSale;

    public SaleController(RegisterSaleInPort registerSale) {
        this.registerSale = registerSale;
    }

    public Mono<String> register(String code) {
        return registerSale.execute(code);
    }
}
