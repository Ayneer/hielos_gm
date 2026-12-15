package modulesfixture.invalid.gatewaytousecase.model.sales.gateways.repository;

import modulesfixture.invalid.gatewaytousecase.model.sales.entity.Sale;
import modulesfixture.invalid.gatewaytousecase.usecase.sales.RegisterSaleCommand;

/**
 * A gateway that uses the data of a use case.
 */
public interface SaleRepository {

    Sale save(RegisterSaleCommand command);
}
