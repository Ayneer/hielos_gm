package idempotencyfixture;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Sinks;

/**
 * NFR-DATA-003: what the sample flow does when it reaches a named step.
 *
 * <p>By default every step goes on. A test can hold a step until it releases it, so that a second
 * request arrives while the first one is still open, or make a step fail once.
 */
@Component
public class StepGate {

    private final Map<String, Sinks.Empty<Void>> held = new ConcurrentHashMap<>();
    private final Map<String, Sinks.Empty<Void>> reached = new ConcurrentHashMap<>();
    private final Set<String> failOnce = ConcurrentHashMap.newKeySet();

    /** Makes the step wait until {@link #release(String)}. */
    public void holdAt(String step) {
        held.put(step, Sinks.empty());
    }

    /** Lets the flows waiting at the step go on. */
    public void release(String step) {
        held.remove(step).tryEmitEmpty();
    }

    /** Makes the next flow that reaches the step fail with an {@link IllegalStateException}. */
    public void failOnceAt(String step) {
        failOnce.add(step);
    }

    /** Every step goes on again, and no step counts as reached. */
    public void reset() {
        held.values().forEach(Sinks.Empty::tryEmitEmpty);
        held.clear();
        reached.clear();
        failOnce.clear();
    }

    /** Completes when a flow reaches the step. */
    public Mono<Void> whenReached(String step) {
        return sink(step).asMono();
    }

    /** Called by the flow at each step. */
    public Mono<Void> check(String step) {
        return Mono.defer(() -> {
            sink(step).tryEmitEmpty();
            if (failOnce.remove(step)) {
                return Mono.error(new IllegalStateException("Planned failure at " + step));
            }
            Sinks.Empty<Void> gate = held.get(step);
            return gate == null ? Mono.empty() : gate.asMono();
        });
    }

    private Sinks.Empty<Void> sink(String step) {
        return reached.computeIfAbsent(step, name -> Sinks.empty());
    }
}
