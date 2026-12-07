package modulesfixture.valid.inventory.model;

/**
 * Units of a product available in inventory.
 */
public record Stock(String productCode, int quantity) {

    public Stock reserve(int units) {
        return new Stock(productCode, quantity - units);
    }
}
