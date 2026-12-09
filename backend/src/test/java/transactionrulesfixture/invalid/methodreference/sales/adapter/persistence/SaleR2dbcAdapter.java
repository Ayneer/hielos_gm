package transactionrulesfixture.invalid.methodreference.sales.adapter.persistence;

import reactor.core.publisher.Mono;

/**
 * Subscribes on its own, outside the transaction of the caller.
 */
public class SaleR2dbcAdapter {

    public Object save(String code) {
        java.util.function.Function<Mono<String>, String> wait = Mono::block;
        return wait.apply(Mono.just(code));
    }
}
