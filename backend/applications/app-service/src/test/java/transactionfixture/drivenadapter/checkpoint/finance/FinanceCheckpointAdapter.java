package transactionfixture.drivenadapter.checkpoint.finance;

import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import transactionfixture.FaultPlan;
import transactionfixture.model.finance.gateways.FinanceCheckpointGateway;

/**
 * Applies the fault plan of the test at each step of the module.
 */
@Component
public class FinanceCheckpointAdapter implements FinanceCheckpointGateway {

    private final FaultPlan plan;

    public FinanceCheckpointAdapter(FaultPlan plan) {
        this.plan = plan;
    }

    @Override
    public Mono<Void> reach(String step) {
        return plan.check(step);
    }
}
