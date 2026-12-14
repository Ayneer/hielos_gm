package transactionfixture.drivenadapter.checkpoint.sales;

import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import transactionfixture.FaultPlan;
import transactionfixture.model.sales.gateways.SaleCheckpointGateway;

/**
 * Applies the fault plan of the test at each step of the module.
 */
@Component
public class SaleCheckpointAdapter implements SaleCheckpointGateway {

    private final FaultPlan plan;

    public SaleCheckpointAdapter(FaultPlan plan) {
        this.plan = plan;
    }

    @Override
    public Mono<Void> reach(String step) {
        return plan.check(step);
    }
}
