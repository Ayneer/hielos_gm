package conventionsfixture.valid.sales.adapter.persistence;

import conventionsfixture.valid.sales.model.Sale;

/**
 * Sample database row.
 */
public record SaleRow(String id) {

    Sale toSale() {
        return new Sale(id);
    }
}
