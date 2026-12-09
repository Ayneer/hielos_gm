package transactionfixture;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Sinks;

/**
 * NFR-DATA-002: what the sample flows do when they reach a named step.
 *
 * <p>By default every step goes on. A test can make a step fail, wait for ever (so that the test
 * cancels the flow there) or wait for a while, and can wait until a step is reached.
 */
@Component
public class FaultPlan {

    private final Map<String, Mono<Void>> actions = new ConcurrentHashMap<>();
    private final Map<String, Sinks.Empty<Void>> reached = new ConcurrentHashMap<>();

    /** Makes the step fail with an {@link IllegalStateException}. */
    public void failAt(String step) {
        actions.put(step, Mono.error(() -> new IllegalStateException("Planned failure at " + step)));
    }

    /** Makes the step wait for ever, so that the flow can be cancelled there. */
    public void hangAt(String step) {
        actions.put(step, Mono.never());
    }

    /** Makes the step wait for the given time before going on. */
    public void pauseAt(String step, Duration pause) {
        actions.put(step, Mono.delay(pause).then());
    }

    /** Every step goes on again, and no step counts as reached. */
    public void reset() {
        actions.clear();
        reached.clear();
    }

    /** Completes when a flow reaches the step. */
    public Mono<Void> whenReached(String step) {
        return sink(step).asMono();
    }

    /** Called by the flows at each step. */
    public Mono<Void> check(String step) {
        return Mono.defer(() -> {
            sink(step).tryEmitEmpty();
            return actions.getOrDefault(step, Mono.empty());
        });
    }

    private Sinks.Empty<Void> sink(String step) {
        return reached.computeIfAbsent(step, name -> Sinks.empty());
    }
}
