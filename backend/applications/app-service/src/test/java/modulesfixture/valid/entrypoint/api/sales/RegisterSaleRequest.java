package modulesfixture.valid.entrypoint.api.sales;

/**
 * Body of the sample request.
 */
public record RegisterSaleRequest(String productId, int quantity) {
}
