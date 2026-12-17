package idempotencyfixture.usecase.sales.registersale;

import co.hielosgm.usecase.idempotency.applyidempotency.ApplyIdempotencyCommand;
import co.hielosgm.usecase.idempotency.applyidempotency.ApplyIdempotencyUseCase;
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

    private final ApplyIdempotencyUseCase applyIdempotencyUseCase;
    private final SaleRepository salesRepository;
    private final SaleCheckpointService checkpointsService;
    private final Clock clock;

    public RegisterSaleUseCase(ApplyIdempotencyUseCase applyIdempotencyUseCase, SaleRepository salesRepository,
            SaleCheckpointService checkpointsService, Clock clock) {
        this.applyIdempotencyUseCase = applyIdempotencyUseCase;
        this.salesRepository = salesRepository;
        this.checkpointsService = checkpointsService;
        this.clock = clock;
    }

    public Mono<SaleResult> execute(RegisterSaleCommand command) {
        // Building the request data can fail (Map.of rejects null), so it runs on subscription and any
        // error travels inside the Mono instead of being thrown by this call.
        return Mono.defer(() -> {
            Map<String, Object> request = Map.of("customer", command.customer(), "amount", command.amount());
            ApplyIdempotencyCommand idempotency = new ApplyIdempotencyCommand(command.organizationId(),
                    command.key(), OPERATION, request);
            return applyIdempotencyUseCase.execute(idempotency, SaleResult.class, () -> register(command));
        });
    }

    private Mono<SaleResult> register(RegisterSaleCommand command) {
        Sale sale = new Sale(null, command.organizationId(), command.customer(), command.amount(), Instant.now(clock));
        return salesRepository.save(sale)
                .flatMap(saved -> checkpointsService.check(SaleCheckpointService.SALE_SAVED).thenReturn(saved))
                .map(saved -> new SaleResult("OP-%06d".formatted(saved.id()), saved.customer(), saved.amount(),
                        saved.createdAt()));
    }
}
