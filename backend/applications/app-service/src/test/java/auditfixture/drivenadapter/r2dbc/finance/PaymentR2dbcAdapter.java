package auditfixture.drivenadapter.r2dbc.finance;

import auditfixture.model.finance.gateways.repository.PaymentRepository;
import java.math.BigDecimal;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/**
 * Sample payments with R2DBC.
 */
@Component
public class PaymentR2dbcAdapter implements PaymentRepository {

    private final DatabaseClient client;

    public PaymentR2dbcAdapter(DatabaseClient client) {
        this.client = client;
    }

    @Override
    public Mono<BigDecimal> findAmount(long paymentId) {
        return client.sql("SELECT amount FROM finance_audit_fixture.payment WHERE id = :id FOR UPDATE")
                .bind("id", paymentId)
                .map((row, metadata) -> row.get("amount", BigDecimal.class))
                .one();
    }

    @Override
    public Mono<Void> updateAmount(long paymentId, BigDecimal amount) {
        return client.sql("UPDATE finance_audit_fixture.payment SET amount = :amount WHERE id = :id")
                .bind("id", paymentId)
                .bind("amount", amount)
                .then();
    }
}
