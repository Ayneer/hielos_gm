package transactionrulesfixture.valid.usecase.sales;

import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;
import transactionrulesfixture.valid.model.sales.entity.Sale;
import transactionrulesfixture.valid.model.sales.gateways.repository.SaleRepository;

/**
 * Defines the transaction and returns the flow without subscribing to it.
 */
@Transactional
public class RegisterSaleUseCase {

    private final SaleRepository repository;

    public RegisterSaleUseCase(SaleRepository repository) {
        this.repository = repository;
    }

    public Mono<String> execute(String code) {
        return repository.save(new Sale(code).block()).map(Sale::code);
    }
}
