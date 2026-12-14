package modulesfixture.invalid.modeltogateway.model.sales;

import modulesfixture.invalid.modeltogateway.model.sales.gateways.SaleRepository;

/**
 * An entity that uses a gateway.
 */
public record Sale(String id, SaleRepository repository) {
}
