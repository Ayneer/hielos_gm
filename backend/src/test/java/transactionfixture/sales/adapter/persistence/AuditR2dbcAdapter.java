package transactionfixture.sales.adapter.persistence;

import org.springframework.data.r2dbc.core.R2dbcEntityTemplate;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import transactionfixture.sales.port.out.AuditLogPort;

/**
 * Audit entries with R2DBC; the table only accepts entries with a note.
 */
@Component
public class AuditR2dbcAdapter implements AuditLogPort {

    private final R2dbcEntityTemplate template;

    public AuditR2dbcAdapter(R2dbcEntityTemplate template) {
        this.template = template;
    }

    @Override
    public Mono<Void> record(long saleId, String note) {
        return template.insert(new AuditEntryRow(null, saleId, note)).then();
    }
}
