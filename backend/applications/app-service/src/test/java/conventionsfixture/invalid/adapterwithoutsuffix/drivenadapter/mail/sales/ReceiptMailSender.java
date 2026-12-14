package conventionsfixture.invalid.adapterwithoutsuffix.drivenadapter.mail.sales;

import conventionsfixture.invalid.adapterwithoutsuffix.model.sales.gateways.ReceiptGateway;

/**
 * Implements a gateway without the suffix Adapter.
 */
public class ReceiptMailSender implements ReceiptGateway {

    @Override
    public void send(String saleId) {
        // The sample sends nothing.
    }
}
