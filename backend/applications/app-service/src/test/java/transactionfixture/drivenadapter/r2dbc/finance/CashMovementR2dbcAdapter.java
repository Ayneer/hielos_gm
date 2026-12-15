package transactionfixture.drivenadapter.r2dbc.finance;

import java.math.BigDecimal;
import org.springframework.data.r2dbc.core.R2dbcEntityTemplate;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import transactionfixture.model.finance.gateways.repository.CashMovementRepository;

/**
 * Cash movements with R2DBC.
 */
@Component
public class CashMovementR2dbcAdapter implements CashMovementRepository {

    private final R2dbcEntityTemplate template;

    public CashMovementR2dbcAdapter(R2dbcEntityTemplate template) {
        this.template = template;
    }

    @Override
    public Mono<Void> record(long accountId, BigDecimal amount) {
        return template.insert(new CashMovementRow(null, accountId, amount)).then();
    }
}
