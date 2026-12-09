package modulesfixture.invalid.usecasewithweb.sales.usecase;

import modulesfixture.invalid.usecasewithweb.sales.port.in.RegisterSaleInPort;
import org.springframework.http.HttpStatus;

/**
 * A use case must not know HTTP.
 */
public class RegisterSaleUseCase implements RegisterSaleInPort {

    @Override
    public int execute() {
        return HttpStatus.CREATED.value();
    }
}
