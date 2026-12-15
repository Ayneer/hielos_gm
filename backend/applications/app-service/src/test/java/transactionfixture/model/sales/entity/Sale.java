package transactionfixture.model.sales.entity;

import transactionfixture.model.sales.enums.SaleStatus;

/**
 * Sample sale with its state and the version used for optimistic locking. The identifier is
 * {@code null} until the sale is stored.
 */
public record Sale(Long id, SaleStatus status, long version) {

    /** A new sale that is not stored yet. */
    public static Sale pending() {
        return new Sale(null, SaleStatus.PENDING, 0);
    }

    /** Returns the sale in the state COMPLETED. */
    public Sale complete() {
        return new Sale(id, SaleStatus.COMPLETED, version);
    }
}
