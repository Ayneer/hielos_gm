package transactionrulesfixture.invalid.blockoptional.drivenadapter.r2dbc.sales;

import reactor.core.publisher.Mono;

/**
 * Subscribes on its own, outside the transaction of the caller.
 */
public class SaleR2dbcAdapter {

    public Object save(String code) {
        return Mono.just(code).blockOptional();
    }
}
