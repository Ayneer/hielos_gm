package conventionsfixture.invalid.adapterwithoutsuffix.drivenadapter.mail.sales;

import conventionsfixture.invalid.adapterwithoutsuffix.model.sales.gateways.service.ReceiptService;

/**
 * Implements a gateway without the suffix Adapter.
 */
public class ReceiptMailSender implements ReceiptService {

    @Override
    public void send(String saleId) {
        // The sample sends nothing.
    }
}
