package modulesfixture.valid.usecase.sales;

import modulesfixture.valid.model.shared.value.MoneyValue;

/**
 * Result of the sample use case.
 */
public record SaleResult(String saleId, MoneyValue total) {
}
