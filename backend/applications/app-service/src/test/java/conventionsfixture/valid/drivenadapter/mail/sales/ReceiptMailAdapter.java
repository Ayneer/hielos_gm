package conventionsfixture.valid.drivenadapter.mail.sales;

import conventionsfixture.valid.model.sales.entity.Sale;
import conventionsfixture.valid.model.sales.gateways.service.ReceiptService;

/**
 * Sample adapter of another technology.
 */
public class ReceiptMailAdapter implements ReceiptService {

    @Override
    public void send(Sale sale) {
        // The sample sends nothing.
    }
}
