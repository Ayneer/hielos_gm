package transactionrulesfixture.invalid.blockoptional.sales.adapter.persistence;

import reactor.core.publisher.Mono;

/**
 * Subscribes on its own, outside the transaction of the caller.
 */
public class SaleR2dbcAdapter {

    public Object save(String code) {
        return Mono.just(code).blockOptional();
    }
}
