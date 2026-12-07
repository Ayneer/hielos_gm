package conventionsfixture.valid.sales.port.out;

import conventionsfixture.valid.sales.model.Sale;

/**
 * Sample output port.
 */
public interface SaleRepositoryPort {

    Sale save(Sale sale);
}
