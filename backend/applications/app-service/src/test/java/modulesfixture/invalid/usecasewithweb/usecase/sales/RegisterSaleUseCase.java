package modulesfixture.invalid.usecasewithweb.usecase.sales;

import org.springframework.http.HttpStatus;

/**
 * A use case that uses WebFlux types.
 */
public class RegisterSaleUseCase {

    private final HttpStatus status = HttpStatus.CREATED;

    public String execute(String code) {
        return code;
    }
}
