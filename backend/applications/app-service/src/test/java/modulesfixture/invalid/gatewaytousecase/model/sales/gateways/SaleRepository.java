package modulesfixture.invalid.gatewaytousecase.model.sales.gateways;

import modulesfixture.invalid.gatewaytousecase.model.sales.Sale;
import modulesfixture.invalid.gatewaytousecase.usecase.sales.RegisterSaleCommand;

/**
 * A gateway that uses the data of a use case.
 */
public interface SaleRepository {

    Sale save(RegisterSaleCommand command);
}
