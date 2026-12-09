package transactionfixture.finance.adapter.checkpoint;

import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import transactionfixture.FaultPlan;
import transactionfixture.finance.port.out.FinanceCheckpointPort;

/**
 * Applies the fault plan of the test at each step of the module.
 */
@Component
public class FinanceCheckpointAdapter implements FinanceCheckpointPort {

    private final FaultPlan plan;

    public FinanceCheckpointAdapter(FaultPlan plan) {
        this.plan = plan;
    }

    @Override
    public Mono<Void> reach(String step) {
        return plan.check(step);
    }
}
