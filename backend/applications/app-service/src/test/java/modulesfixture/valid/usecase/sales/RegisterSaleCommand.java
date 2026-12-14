package modulesfixture.valid.usecase.sales;

/**
 * Command of the sample use case.
 */
public record RegisterSaleCommand(String productId, int quantity) {
}
