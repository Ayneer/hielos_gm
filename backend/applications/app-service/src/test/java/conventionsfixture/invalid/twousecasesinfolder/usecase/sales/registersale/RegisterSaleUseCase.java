package conventionsfixture.invalid.twousecasesinfolder.usecase.sales.registersale;

/**
 * Invalid sample: one of two use cases in the same folder.
 */
public class RegisterSaleUseCase {

    public String execute(String customerId) {
        return customerId;
    }
}
