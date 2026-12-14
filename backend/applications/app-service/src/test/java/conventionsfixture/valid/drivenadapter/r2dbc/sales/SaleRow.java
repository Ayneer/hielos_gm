package conventionsfixture.valid.drivenadapter.r2dbc.sales;

import conventionsfixture.valid.model.sales.Sale;

/**
 * Sample database row.
 */
public record SaleRow(String id) {

    Sale toSale() {
        return new Sale(id);
    }
}
