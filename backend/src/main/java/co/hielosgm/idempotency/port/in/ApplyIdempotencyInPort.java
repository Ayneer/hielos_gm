package co.hielosgm.idempotency.port.in;

import java.util.function.Supplier;
import reactor.core.publisher.Mono;

/**
 * NFR-DATA-003: runs an operation that creates effects at most once per key, and gives every retry
 * the original result.
 *
 * <p>Call it from the use case of the operation, inside its transaction: the key, the effects and
 * the result are confirmed together or not at all. While the first attempt is running, a retry with
 * the same key waits for it.
 */
public interface ApplyIdempotencyInPort {

    /**
     * Runs the operation the first time the key arrives and saves its result; afterwards returns the
     * saved result without running it again.
     *
     * @param command the organization, the key, the operation and its data
     * @param resultType the type of the result, to read the saved result back
     * @param operation the effects to create, run at most once per key
     * @param <T> the type of the result
     * @return the original result, or {@link co.hielosgm.idempotency.model.IdempotencyKeyReusedException}
     *     when the key was used by a different request
     */
    <T> Mono<T> execute(ApplyIdempotencyCommand command, Class<T> resultType, Supplier<Mono<T>> operation);
}
