package transactionfixture.sales.port.out;

import reactor.core.publisher.Mono;

/**
 * Writes the audit entry of a sale in the same transaction as the sale.
 */
public interface AuditLogPort {

    Mono<Void> record(long saleId, String note);
}
