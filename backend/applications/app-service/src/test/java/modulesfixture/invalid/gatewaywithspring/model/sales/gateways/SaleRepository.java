package modulesfixture.invalid.gatewaywithspring.model.sales.gateways;

import modulesfixture.invalid.gatewaywithspring.model.sales.Sale;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;

/**
 * A gateway that extends a Spring Data repository.
 */
public interface SaleRepository extends ReactiveCrudRepository<Sale, String> {
}
