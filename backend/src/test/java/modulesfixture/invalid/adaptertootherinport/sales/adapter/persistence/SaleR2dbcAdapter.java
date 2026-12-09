package modulesfixture.invalid.adaptertootherinport.sales.adapter.persistence;

import modulesfixture.invalid.adaptertootherinport.inventory.port.in.ReserveStockInPort;
import modulesfixture.invalid.adaptertootherinport.sales.port.out.SaleRepositoryPort;

/**
 * Only use cases and controllers may call input ports, even those of another module.
 */
public class SaleR2dbcAdapter implements SaleRepositoryPort {

    private final ReserveStockInPort reserveStock;

    public SaleR2dbcAdapter(ReserveStockInPort reserveStock) {
        this.reserveStock = reserveStock;
    }

    @Override
    public int count() {
        return reserveStock.execute();
    }
}
