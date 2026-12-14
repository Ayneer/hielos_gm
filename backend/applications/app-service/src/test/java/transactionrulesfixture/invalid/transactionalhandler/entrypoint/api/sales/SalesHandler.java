package transactionrulesfixture.invalid.transactionalhandler.entrypoint.api.sales;

import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

/**
 * A handler method that opens the transaction instead of the use case.
 */
public class SalesHandler {

    @Transactional
    public Mono<String> register(String code) {
        return Mono.just(code);
    }
}
