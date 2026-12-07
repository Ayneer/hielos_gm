package modulesfixture.invalid.inporttooutport.sales.port.in;

import modulesfixture.invalid.inporttooutport.sales.port.out.SaleRepositoryPort;

/**
 * An input port must not expose an output port.
 */
public interface RegisterSalePort {

    SaleRepositoryPort repository();
}
