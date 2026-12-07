package modulesfixture.invalid.modelwithreactor.sales.model;

import reactor.core.publisher.Mono;

/**
 * The model must not depend on Reactor.
 */
public record Sale(int quantity) {

    public Mono<Integer> quantityLater() {
        return Mono.just(quantity);
    }
}
