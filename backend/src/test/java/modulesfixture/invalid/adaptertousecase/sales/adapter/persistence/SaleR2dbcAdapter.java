package modulesfixture.invalid.adaptertousecase.sales.adapter.persistence;

import modulesfixture.invalid.adaptertousecase.sales.port.out.SaleRepositoryPort;
import modulesfixture.invalid.adaptertousecase.sales.usecase.RegisterSaleUseCase;

/**
 * An adapter must not call a use case.
 */
public class SaleR2dbcAdapter implements SaleRepositoryPort {

    @Override
    public int count() {
        return new RegisterSaleUseCase().register();
    }
}
