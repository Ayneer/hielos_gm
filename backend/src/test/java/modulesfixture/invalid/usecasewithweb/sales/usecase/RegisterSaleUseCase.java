package modulesfixture.invalid.usecasewithweb.sales.usecase;

import modulesfixture.invalid.usecasewithweb.sales.port.in.RegisterSalePort;
import org.springframework.http.HttpStatus;

/**
 * A use case must not know HTTP.
 */
public class RegisterSaleUseCase implements RegisterSalePort {

    @Override
    public int register() {
        return HttpStatus.CREATED.value();
    }
}
