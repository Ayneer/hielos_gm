package conventionsfixture.invalid.usecaseoutsidefolder.usecase.sales;

/**
 * Invalid sample: a use case directly in its module, not in its own folder.
 */
public class RegisterSaleUseCase {

    public String execute(String customerId) {
        return customerId;
    }
}
