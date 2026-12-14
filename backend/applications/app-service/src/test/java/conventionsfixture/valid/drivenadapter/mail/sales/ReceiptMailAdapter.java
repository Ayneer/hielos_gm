package conventionsfixture.valid.drivenadapter.mail.sales;

import conventionsfixture.valid.model.sales.Sale;
import conventionsfixture.valid.model.sales.gateways.ReceiptGateway;

/**
 * Sample adapter of another technology.
 */
public class ReceiptMailAdapter implements ReceiptGateway {

    @Override
    public void send(Sale sale) {
        // The sample sends nothing.
    }
}
