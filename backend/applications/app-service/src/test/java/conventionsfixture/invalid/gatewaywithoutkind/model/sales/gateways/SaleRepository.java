package conventionsfixture.invalid.gatewaywithoutkind.model.sales.gateways;

/**
 * A port directly in gateways, without the package repository or service.
 */
public interface SaleRepository {

    void save(String id);
}
