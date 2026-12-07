package modulesfixture.valid.sales.controller;

import modulesfixture.valid.sales.port.in.RegisterSaleCommand;
import modulesfixture.valid.sales.port.in.RegisterSalePort;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
public class SaleController {

    private final RegisterSalePort registerSale;

    public SaleController(RegisterSalePort registerSale) {
        this.registerSale = registerSale;
    }

    @PostMapping("/api/v1/sales")
    public Mono<SaleResponse> register(@RequestBody RegisterSaleRequest request) {
        return registerSale.register(new RegisterSaleCommand(request.productCode(), request.quantity()))
                .map(result -> new SaleResponse(result.productCode(), result.remainingStock()));
    }
}
