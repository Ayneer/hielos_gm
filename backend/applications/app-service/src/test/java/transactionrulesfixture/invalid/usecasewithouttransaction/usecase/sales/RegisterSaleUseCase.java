package transactionrulesfixture.invalid.usecasewithouttransaction.usecase.sales;

import reactor.core.publisher.Mono;

/**
 * A use case without @Transactional: its writes would not be confirmed together.
 */
public class RegisterSaleUseCase {

    public Mono<String> execute(String code) {
        return Mono.just(code);
    }
}
