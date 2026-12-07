package modulesfixture.invalid.adaptertousecase.sales.usecase;

import modulesfixture.invalid.adaptertousecase.sales.port.in.RegisterSalePort;

public class RegisterSaleUseCase implements RegisterSalePort {

    @Override
    public int register() {
        return 1;
    }
}
