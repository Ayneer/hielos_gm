package modulesfixture.invalid.modeltousecase.model.sales.entity;

import modulesfixture.invalid.modeltousecase.usecase.sales.SaleResult;

/**
 * An entity that uses the data of a use case.
 */
public record Sale(String id, SaleResult result) {
}
