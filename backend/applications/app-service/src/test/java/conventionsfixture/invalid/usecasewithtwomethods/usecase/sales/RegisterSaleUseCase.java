package conventionsfixture.invalid.usecasewithtwomethods.usecase.sales;

/**
 * A use case with two public actions.
 */
public class RegisterSaleUseCase {

    public String execute(String customerId) {
        return customerId;
    }

    public String cancel(String saleId) {
        return saleId;
    }
}
