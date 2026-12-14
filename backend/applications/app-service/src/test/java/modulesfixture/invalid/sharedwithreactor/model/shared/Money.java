package modulesfixture.invalid.sharedwithreactor.model.shared;

import reactor.core.publisher.Mono;

/**
 * The module shared uses Reactor.
 */
public record Money(String amount) {

    Mono<Money> asMono() {
        return Mono.just(this);
    }
}
