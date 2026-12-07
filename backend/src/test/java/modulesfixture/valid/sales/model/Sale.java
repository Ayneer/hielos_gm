package modulesfixture.valid.sales.model;

import modulesfixture.valid.shared.Money;

public record Sale(String productCode, int quantity, Money total) {
}
