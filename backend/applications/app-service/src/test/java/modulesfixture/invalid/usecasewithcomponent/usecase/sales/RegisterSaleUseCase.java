package modulesfixture.invalid.usecasewithcomponent.usecase.sales;

import org.springframework.stereotype.Component;

/**
 * A use case with a Spring stereotype: UseCasesConfig registers use cases.
 */
@Component
public class RegisterSaleUseCase {

    public String execute(String code) {
        return code;
    }
}
