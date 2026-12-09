package idempotencyfixture.sales.usecase;

import co.hielosgm.idempotency.port.in.ApplyIdempotencyCommand;
import co.hielosgm.idempotency.port.in.ApplyIdempotencyInPort;
import idempotencyfixture.sales.model.Sale;
import idempotencyfixture.sales.port.in.RegisterSaleCommand;
import idempotencyfixture.sales.port.in.RegisterSaleInPort;
import idempotencyfixture.sales.port.in.SaleResult;
import idempotencyfixture.sales.port.out.SaleCheckpointPort;
import idempotencyfixture.sales.port.out.SaleRepositoryPort;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

/**
 * Registers a sample sale through the input port of the module idempotency, in one transaction:
 * the key, the sale and the saved result are confirmed together.
 */
@Component
@Transactional
public class RegisterSaleUseCase implements RegisterSaleInPort {

    static final String OPERATION = "sales.register-sale";

    private final ApplyIdempotencyInPort applyIdempotency;
    private final SaleRepositoryPort sales;
    private final SaleCheckpointPort checkpoints;
    private final Clock clock;

    public RegisterSaleUseCase(ApplyIdempotencyInPort applyIdempotency, SaleRepositoryPort sales,
            SaleCheckpointPort checkpoints, Clock clock) {
        this.applyIdempotency = applyIdempotency;
        this.sales = sales;
        this.checkpoints = checkpoints;
        this.clock = clock;
    }

    @Override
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
                .flatMap(saved -> checkpoints.check(SaleCheckpointPort.SALE_SAVED).thenReturn(saved))
                .map(saved -> new SaleResult("OP-%06d".formatted(saved.id()), saved.customer(), saved.amount(),
                        saved.createdAt()));
    }
}
