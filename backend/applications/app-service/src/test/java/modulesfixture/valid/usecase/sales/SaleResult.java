package modulesfixture.valid.usecase.sales;

import modulesfixture.valid.model.shared.Money;

/**
 * Result of the sample use case.
 */
public record SaleResult(String saleId, Money total) {
}
