package transactionfixture.finance.adapter.persistence;

import java.math.BigDecimal;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

/**
 * Row of the sample table {@code finance_fixture.cash_movement}.
 */
@Table(schema = "finance_fixture", name = "cash_movement")
public record CashMovementRow(@Id Long id, Long accountId, BigDecimal amount) {
}
