package conventionsfixture.valid.sales.controller;

import org.springframework.web.bind.annotation.RestController;

/**
 * Sample controller.
 */
@RestController
public class SaleController {

    SaleResponse register(RegisterSaleRequest request) {
        return new SaleResponse(request.customerId());
    }
}
