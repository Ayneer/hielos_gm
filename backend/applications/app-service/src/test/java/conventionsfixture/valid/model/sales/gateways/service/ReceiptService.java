package conventionsfixture.valid.model.sales.gateways.service;

import conventionsfixture.valid.model.sales.entity.Sale;

/**
 * Sample gateway to another external service.
 */
public interface ReceiptService {

    void send(Sale sale);
}
