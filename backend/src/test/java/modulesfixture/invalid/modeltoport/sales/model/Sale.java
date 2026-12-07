package modulesfixture.invalid.modeltoport.sales.model;

import modulesfixture.invalid.modeltoport.sales.port.in.SaleResult;

/**
 * The model must not know the input port.
 */
public record Sale(int quantity) {

    public SaleResult toResult() {
        return new SaleResult(quantity);
    }
}
