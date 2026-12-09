package transactionrulesfixture.invalid.transactionaladapter.sales.adapter.persistence;

import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

/**
 * An adapter that opens its own transaction.
 */
@Transactional
public class SaleR2dbcAdapter {

    public Mono<String> save(String code) {
        return Mono.just(code);
    }
}
