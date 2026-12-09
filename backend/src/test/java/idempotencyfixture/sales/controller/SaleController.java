package idempotencyfixture.sales.controller;

import co.hielosgm.idempotency.model.IdempotencyKey;
import idempotencyfixture.sales.port.in.RegisterSaleCommand;
import idempotencyfixture.sales.port.in.RegisterSaleInPort;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

/**
 * Sample endpoint that creates effects: the header {@code Idempotency-Key} is required and must be a
 * UUID. Until the session exists, the organization comes in a header of the sample.
 */
@RestController
public class SaleController {

    /** Header of the sample that stands for the organization of the session. */
    public static final String ORGANIZATION_HEADER = "X-Fixture-Organization";

    private final RegisterSaleInPort registerSale;

    public SaleController(RegisterSaleInPort registerSale) {
        this.registerSale = registerSale;
    }

    @PostMapping("/api/v1/fixture/sales")
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<SaleResponse> register(@RequestHeader(IdempotencyKey.HEADER) UUID key,
            @RequestHeader(ORGANIZATION_HEADER) UUID organizationId, @RequestBody RegisterSaleRequest request) {
        return registerSale.execute(new RegisterSaleCommand(organizationId, new IdempotencyKey(key),
                        request.customer(), request.amount()))
                .map(sale -> new SaleResponse(sale.number(), sale.customer(), sale.amount(), sale.createdAt()));
    }
}
