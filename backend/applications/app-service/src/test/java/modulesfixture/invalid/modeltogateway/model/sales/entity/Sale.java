package modulesfixture.invalid.modeltogateway.model.sales.entity;

import modulesfixture.invalid.modeltogateway.model.sales.gateways.repository.SaleRepository;

/**
 * An entity that uses a gateway.
 */
public record Sale(String id, SaleRepository repository) {
}
