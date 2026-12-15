package transactionfixture.model.sales.gateways.service;

import reactor.core.publisher.Mono;

/**
 * Writes the audit entry of a sale in the same transaction as the sale.
 */
public interface AuditLogService {

    Mono<Void> record(long saleId, String note);
}
