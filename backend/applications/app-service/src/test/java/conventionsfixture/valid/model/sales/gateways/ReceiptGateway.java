package conventionsfixture.valid.model.sales.gateways;

import conventionsfixture.valid.model.sales.Sale;

/**
 * Sample gateway to another external service.
 */
public interface ReceiptGateway {

    void send(Sale sale);
}
