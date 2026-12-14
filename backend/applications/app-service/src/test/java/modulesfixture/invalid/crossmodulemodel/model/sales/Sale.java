package modulesfixture.invalid.crossmodulemodel.model.sales;

import modulesfixture.invalid.crossmodulemodel.model.inventory.Stock;

/**
 * The model of a module uses the model of another module.
 */
public record Sale(String id, Stock stock) {
}
