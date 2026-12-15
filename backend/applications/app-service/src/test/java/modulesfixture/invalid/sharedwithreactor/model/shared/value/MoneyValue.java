package modulesfixture.invalid.sharedwithreactor.model.shared.value;

import reactor.core.publisher.Mono;

/**
 * The module shared uses Reactor.
 */
public record MoneyValue(String amount) {

    Mono<MoneyValue> asMono() {
        return Mono.just(this);
    }
}
