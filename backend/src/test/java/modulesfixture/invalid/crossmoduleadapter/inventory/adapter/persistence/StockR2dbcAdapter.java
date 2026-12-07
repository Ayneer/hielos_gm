package modulesfixture.invalid.crossmoduleadapter.inventory.adapter.persistence;

import modulesfixture.invalid.crossmoduleadapter.inventory.port.out.StockRepositoryPort;

public class StockR2dbcAdapter implements StockRepositoryPort {

    @Override
    public int count() {
        return 0;
    }
}
