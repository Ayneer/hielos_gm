package modulesfixture.invalid.controllertooutport.sales.controller;

import modulesfixture.invalid.controllertooutport.sales.port.out.SaleRepositoryPort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Skips the use case and reads the output port directly.
 */
@RestController
public class SaleController {

    private final SaleRepositoryPort repository;

    public SaleController(SaleRepositoryPort repository) {
        this.repository = repository;
    }

    @GetMapping("/api/v1/sales/count")
    public int count() {
        return repository.count();
    }
}
