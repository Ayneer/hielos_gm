package conventionsfixture.invalid.usecaseinterface.usecase.sales;

/**
 * A use case declared as an interface instead of a class.
 */
public interface RegisterSaleUseCase {

    String execute(String customerId);
}
