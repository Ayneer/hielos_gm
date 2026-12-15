package conventionsfixture.invalid.gatewaysuffix.model.sales.gateways.service;

/**
 * Uses the old suffix Gateway: a port to another service ends with Service.
 */
public interface ReceiptGateway {

    void send(String saleId);
}
