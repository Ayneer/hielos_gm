package transactionrulesfixture.invalid.transactionalcontroller.sales.controller;

import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

/**
 * A controller method that opens the transaction instead of the use case.
 */
public class SaleController {

    @Transactional
    public Mono<String> register(String code) {
        return Mono.just(code);
    }
}
