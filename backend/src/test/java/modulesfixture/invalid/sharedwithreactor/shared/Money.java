package modulesfixture.invalid.sharedwithreactor.shared;

import reactor.core.publisher.Mono;

/**
 * The shared module, like a model, only depends on Java.
 */
public record Money(long cents) {

    public Mono<Long> centsLater() {
        return Mono.just(cents);
    }
}
