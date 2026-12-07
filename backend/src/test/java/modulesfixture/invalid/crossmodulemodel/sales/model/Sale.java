package modulesfixture.invalid.crossmodulemodel.sales.model;

import modulesfixture.invalid.crossmodulemodel.inventory.model.Stock;

/**
 * Uses the model of another module instead of its input port.
 */
public record Sale(Stock stock) {
}
