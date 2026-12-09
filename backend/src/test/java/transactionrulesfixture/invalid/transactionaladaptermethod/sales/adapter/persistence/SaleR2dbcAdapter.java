package transactionrulesfixture.invalid.transactionaladaptermethod.sales.adapter.persistence;

import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

/**
 * An adapter method that opens its own transaction.
 */
public class SaleR2dbcAdapter {

    @Transactional
    public Mono<String> save(String code) {
        return Mono.just(code);
    }
}
