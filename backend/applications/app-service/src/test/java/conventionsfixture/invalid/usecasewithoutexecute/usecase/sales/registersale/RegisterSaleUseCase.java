package conventionsfixture.invalid.usecasewithoutexecute.usecase.sales.registersale;

/**
 * A use case whose single public method is not named execute.
 */
public class RegisterSaleUseCase {

    public String register(String customerId) {
        return customerId;
    }
}
