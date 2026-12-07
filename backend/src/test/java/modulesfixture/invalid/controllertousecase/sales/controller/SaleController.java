package modulesfixture.invalid.controllertousecase.sales.controller;

import modulesfixture.invalid.controllertousecase.sales.usecase.RegisterSaleUseCase;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Depends on the use case class instead of its input port.
 */
@RestController
public class SaleController {

    private final RegisterSaleUseCase registerSale;

    public SaleController(RegisterSaleUseCase registerSale) {
        this.registerSale = registerSale;
    }

    @PostMapping("/api/v1/sales")
    public int register() {
        return registerSale.register();
    }
}
