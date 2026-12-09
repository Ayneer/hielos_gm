package modulesfixture.invalid.controllertousecase.sales.usecase;

import modulesfixture.invalid.controllertousecase.sales.port.in.RegisterSaleInPort;

public class RegisterSaleUseCase implements RegisterSaleInPort {

    @Override
    public int execute() {
        return 1;
    }
}
