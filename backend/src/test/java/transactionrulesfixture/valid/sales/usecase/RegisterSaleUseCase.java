package transactionrulesfixture.valid.sales.usecase;

import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;
import transactionrulesfixture.valid.sales.model.Sale;
import transactionrulesfixture.valid.sales.port.in.RegisterSalePort;
import transactionrulesfixture.valid.sales.port.out.SaleRepositoryPort;

/**
 * Defines the transaction and returns the flow without subscribing to it.
 */
@Transactional
public class RegisterSaleUseCase implements RegisterSalePort {

    private final SaleRepositoryPort repository;

    public RegisterSaleUseCase(SaleRepositoryPort repository) {
        this.repository = repository;
    }

    @Override
    public Mono<String> register(String code) {
        return repository.save(new Sale(code).block()).map(Sale::code);
    }
}
