package transactionrulesfixture.invalid.usecasewithouttransaction.sales.usecase;

import reactor.core.publisher.Mono;

/**
 * A use case without @Transactional: its writes would not be confirmed together.
 */
public class RegisterSaleUseCase {

    public Mono<String> register(String code) {
        return Mono.just(code);
    }
}
