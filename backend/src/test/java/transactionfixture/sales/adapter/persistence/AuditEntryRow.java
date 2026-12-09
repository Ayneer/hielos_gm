package transactionfixture.sales.adapter.persistence;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

/**
 * Row of the sample table {@code sales_fixture.audit_entry}.
 */
@Table(schema = "sales_fixture", name = "audit_entry")
public record AuditEntryRow(@Id Long id, Long saleId, String note) {
}
