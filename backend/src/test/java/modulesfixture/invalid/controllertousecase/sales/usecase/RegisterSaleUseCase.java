package modulesfixture.invalid.controllertousecase.sales.usecase;

import modulesfixture.invalid.controllertousecase.sales.port.in.RegisterSalePort;

public class RegisterSaleUseCase implements RegisterSalePort {

    @Override
    public int register() {
        return 1;
    }
}
