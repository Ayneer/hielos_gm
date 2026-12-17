package idempotencyfixture.entrypoint.api.sales;

import co.hielosgm.model.idempotency.value.IdempotencyKeyValue;
import idempotencyfixture.entrypoint.api.sales.request.RegisterSaleRequest;
import idempotencyfixture.entrypoint.api.sales.response.SaleResponse;
import idempotencyfixture.usecase.sales.registersale.RegisterSaleCommand;
import idempotencyfixture.usecase.sales.registersale.RegisterSaleUseCase;
import java.net.URI;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import org.springframework.web.server.ServerWebInputException;
import reactor.core.publisher.Mono;

/**
 * Sample handler that creates effects: the header {@code Idempotency-Key} is required and must be a
 * UUID, otherwise the answer is 400. Until the session exists, the organization comes in a header of
 * the sample.
 */
@Component
public class SalesHandler {

    /** Header of the sample that stands for the organization of the session. */
    public static final String ORGANIZATION_HEADER = "X-Fixture-Organization";

    private final RegisterSaleUseCase registerSaleUseCase;

    public SalesHandler(RegisterSaleUseCase registerSaleUseCase) {
        this.registerSaleUseCase = registerSaleUseCase;
    }

    /**
     * Registers the sale of the body once per idempotency key and answers 201 with the sale.
     */
    public Mono<ServerResponse> register(ServerRequest request) {
        return Mono.fromSupplier(() -> new IdempotencyKeyValue(uuidHeader(request, IdempotencyKeyValue.HEADER)))
                .zipWith(Mono.fromSupplier(() -> uuidHeader(request, ORGANIZATION_HEADER)))
                .flatMap(keyAndOrganization -> request.bodyToMono(RegisterSaleRequest.class)
                        .flatMap(body -> registerSaleUseCase.execute(new RegisterSaleCommand(keyAndOrganization.getT2(),
                                keyAndOrganization.getT1(), body.customer(), body.amount()))))
                .map(sale -> new SaleResponse(sale.number(), sale.customer(), sale.amount(), sale.createdAt()))
                .flatMap(sale -> ServerResponse.created(URI.create("/api/v1/fixture/sales/" + sale.number()))
                        .bodyValue(sale));
    }

    private static UUID uuidHeader(ServerRequest request, String name) {
        String value = request.headers().firstHeader(name);
        if (value == null) {
            throw new ServerWebInputException("The header " + name + " is required");
        }
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException exception) {
            throw new ServerWebInputException("The header " + name + " must be a UUID");
        }
    }
}
