package co.hielosgm.sales.usecase;

import java.util.List;

/**
 * Registers a sale and keeps the running total of every delivered item.
 */
public class ValidSample {

    private static final String SAVED_MESSAGE = "Venta registrada con éxito";

    private final List<Integer> queueSizes;
    private long supersededAt;

    public ValidSample(List<Integer> queueSizes) {
        this.queueSizes = queueSizes;
    }

    // This comment is exactly one hundred and twenty characters long, which is the maximum line length the rules allow.
    public int paddingTotal() {
        int total = 0;
        for (int size : queueSizes) {
            if (size > 0) {
                total += size;
            }
        }
        return total;
    }

    public String savedMessage() {
        return SAVED_MESSAGE + supersededAt;
    }

    enum DeliveryStatus {
        PENDING,
        PARTIALLY_DELIVERED,
        COMPLETED
    }
}
