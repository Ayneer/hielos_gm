package modulesfixture.invalid.crossmodulemodel.model.sales.entity;

import modulesfixture.invalid.crossmodulemodel.model.inventory.entity.Stock;

/**
 * The model of a module uses the model of another module.
 */
public record Sale(String id, Stock stock) {
}
