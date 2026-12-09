package idempotencyfixture.sales.adapter.checkpoint;

import idempotencyfixture.StepGate;
import idempotencyfixture.sales.port.out.SaleCheckpointPort;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/**
 * Asks the {@link StepGate} of the test what to do at each step.
 */
@Component
public class SaleCheckpointAdapter implements SaleCheckpointPort {

    private final StepGate gate;

    public SaleCheckpointAdapter(StepGate gate) {
        this.gate = gate;
    }

    @Override
    public Mono<Void> check(String step) {
        return gate.check(step);
    }
}
