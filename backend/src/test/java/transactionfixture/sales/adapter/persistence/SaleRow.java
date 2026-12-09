package transactionfixture.sales.adapter.persistence;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.relational.core.mapping.Table;

/**
 * Row of the sample table {@code sales_fixture.sale}.
 */
@Table(schema = "sales_fixture", name = "sale")
public record SaleRow(@Id Long id, String status, @Version Long version) {
}
