package conventionsfixture.invalid.datawithoutusecase.usecase.sales.registersale;

/**
 * Invalid sample: the data of a use case in a folder without its use case.
 *
 * @param customerId the customer of the sale
 */
public record RegisterSaleCommand(String customerId) {
}
