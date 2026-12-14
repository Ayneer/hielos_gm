package transactionfixture.model.sales.gateways;

import reactor.core.publisher.Mono;

/**
 * Writes the audit entry of a sale in the same transaction as the sale.
 */
public interface AuditLogGateway {

    Mono<Void> record(long saleId, String note);
}
