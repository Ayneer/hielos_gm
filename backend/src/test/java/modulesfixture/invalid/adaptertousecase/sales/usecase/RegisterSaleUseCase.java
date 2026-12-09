package modulesfixture.invalid.adaptertousecase.sales.usecase;

import modulesfixture.invalid.adaptertousecase.sales.port.in.RegisterSaleInPort;

public class RegisterSaleUseCase implements RegisterSaleInPort {

    @Override
    public int execute() {
        return 1;
    }
}
