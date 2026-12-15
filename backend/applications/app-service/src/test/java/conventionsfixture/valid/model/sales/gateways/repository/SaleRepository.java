package conventionsfixture.valid.model.sales.gateways.repository;

import conventionsfixture.valid.model.sales.entity.Sale;

/**
 * Sample repository gateway.
 */
public interface SaleRepository {

    Sale save(Sale sale);
}
