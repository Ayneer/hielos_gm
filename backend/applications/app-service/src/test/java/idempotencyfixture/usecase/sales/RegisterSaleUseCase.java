package idempotencyfixture.usecase.sales;

import co.hielosgm.usecase.idempotency.ApplyIdempotencyCommand;
import co.hielosgm.usecase.idempotency.ApplyIdempotencyUseCase;
import idempotencyfixture.model.sales.entity.Sale;
import idempotencyfixture.model.sales.gateways.service.SaleCheckpointService;
import idempotencyfixture.model.sales.gateways.repository.SaleRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

/**
 * Registers a sample sale through the public use case of the module idempotency, in one transaction:
 * the key, the sale and the saved result are confirmed together.
 */
@Transactional
public class RegisterSaleUseCase {

    static final String OPERATION = "sales.register-sale";

    private final ApplyIdempotencyUseCase applyIdempotency;
    private final SaleRepository sales;
    private final SaleCheckpointService checkpoints;
    private final Clock clock;

    public RegisterSaleUseCase(ApplyIdempotencyUseCase applyIdempotency, SaleRepository sales,
            SaleCheckpointService checkpoints, Clock clock) {
        this.applyIdempotency = applyIdempotency;
        this.sales = sales;
        this.checkpoints = checkpoints;
        this.clock = clock;
    }

    public Mono<SaleResult> execute(RegisterSaleCommand command) {
        // Building the request data can fail (Map.of rejects null), so it runs on subscription and any
        // error travels inside the Mono instead of being thrown by this call.
        return Mono.defer(() -> {
            Map<String, Object> request = Map.of("customer", command.customer(), "amount", command.amount());
            ApplyIdempotencyCommand idempotency = new ApplyIdempotencyCommand(command.organizationId(),
                    command.key(), OPERATION, request);
            return applyIdempotency.execute(idempotency, SaleResult.class, () -> register(command));
        });
    }

    private Mono<SaleResult> register(RegisterSaleCommand command) {
        Sale sale = new Sale(null, command.organizationId(), command.customer(), command.amount(), Instant.now(clock));
        return sales.save(sale)
                .flatMap(saved -> checkpoints.check(SaleCheckpointService.SALE_SAVED).thenReturn(saved))
                .map(saved -> new SaleResult("OP-%06d".formatted(saved.id()), saved.customer(), saved.amount(),
                        saved.createdAt()));
    }
}
