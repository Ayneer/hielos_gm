package conventionsfixture.invalid.requestinroot.entrypoint.api.sales;

/**
 * A request in the root of the module instead of the folder request.
 */
public record RegisterSaleRequest(String productId) {
}
