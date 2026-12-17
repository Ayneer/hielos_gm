package conventionsfixture.invalid.usecasewithnestedtype.usecase.sales.registersale;

/**
 * A use case that declares its own data type inside: data belongs to the model or to the Command,
 * Query and Result of the use case.
 */
public class RegisterSaleUseCase {

    public String execute(String customerId) {
        return new Customer(customerId).id();
    }

    private record Customer(String id) {
    }
}
