package transactionrulesfixture.invalid.fluxsubscribe.sales.adapter.persistence;

import reactor.core.publisher.Flux;

/**
 * Subscribes on its own, outside the transaction of the caller.
 */
public class SaleR2dbcAdapter {

    public Object save(String code) {
        return Flux.just(code).subscribe(value -> { });
    }
}
