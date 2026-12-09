package modulesfixture.valid.sales.controller;

import modulesfixture.valid.sales.port.in.RegisterSaleCommand;
import modulesfixture.valid.sales.port.in.RegisterSaleInPort;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
public class SaleController {

    private final RegisterSaleInPort registerSale;

    public SaleController(RegisterSaleInPort registerSale) {
        this.registerSale = registerSale;
    }

    @PostMapping("/api/v1/sales")
    public Mono<SaleResponse> register(@RequestBody RegisterSaleRequest request) {
        return registerSale.execute(new RegisterSaleCommand(request.productCode(), request.quantity()))
                .map(result -> new SaleResponse(result.productCode(), result.remainingStock()));
    }
}
