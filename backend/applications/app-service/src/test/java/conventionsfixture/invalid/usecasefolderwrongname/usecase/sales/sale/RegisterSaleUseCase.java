package conventionsfixture.invalid.usecasefolderwrongname.usecase.sales.sale;

/**
 * Invalid sample: a use case in a folder that is not named like it.
 */
public class RegisterSaleUseCase {

    public String execute(String customerId) {
        return customerId;
    }
}
