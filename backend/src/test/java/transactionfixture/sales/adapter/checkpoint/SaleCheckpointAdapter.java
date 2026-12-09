package transactionfixture.sales.adapter.checkpoint;

import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import transactionfixture.FaultPlan;
import transactionfixture.sales.port.out.SaleCheckpointPort;

/**
 * Applies the fault plan of the test at each step of the module.
 */
@Component
public class SaleCheckpointAdapter implements SaleCheckpointPort {

    private final FaultPlan plan;

    public SaleCheckpointAdapter(FaultPlan plan) {
        this.plan = plan;
    }

    @Override
    public Mono<Void> reach(String step) {
        return plan.check(step);
    }
}
