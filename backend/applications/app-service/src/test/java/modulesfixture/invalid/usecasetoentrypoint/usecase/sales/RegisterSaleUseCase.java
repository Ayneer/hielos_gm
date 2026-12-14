package modulesfixture.invalid.usecasetoentrypoint.usecase.sales;

import modulesfixture.invalid.usecasetoentrypoint.entrypoint.api.sales.SaleResponse;

/**
 * Uses a DTO of the API.
 */
public class RegisterSaleUseCase {

    private final SaleResponse last;

    public RegisterSaleUseCase(SaleResponse last) {
        this.last = last;
    }

    public String execute(String code) {
        return code;
    }
}
