package transactionrulesfixture.valid.sales.controller;

import reactor.core.publisher.Mono;
import transactionrulesfixture.valid.sales.port.in.RegisterSalePort;

/**
 * Returns the flow so that WebFlux subscribes to it.
 */
public class SaleController {

    private final RegisterSalePort registerSale;

    public SaleController(RegisterSalePort registerSale) {
        this.registerSale = registerSale;
    }

    public Mono<String> register(String code) {
        return registerSale.register(code);
    }
}
