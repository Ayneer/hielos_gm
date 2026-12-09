package transactionrulesfixture.invalid.lambda.sales.adapter.persistence;

import reactor.core.publisher.Mono;

/**
 * Subscribes on its own inside a lambda, outside the transaction of the caller.
 */
public class SaleR2dbcAdapter {

    public Object save(String code) {
        Runnable task = () -> Mono.just(code).subscribe();
        task.run();
        return code;
    }
}
