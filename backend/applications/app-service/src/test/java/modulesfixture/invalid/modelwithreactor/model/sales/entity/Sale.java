package modulesfixture.invalid.modelwithreactor.model.sales.entity;

import reactor.core.publisher.Mono;

/**
 * An entity that uses Reactor.
 */
public record Sale(String id) {

    Mono<Sale> asMono() {
        return Mono.just(this);
    }
}
