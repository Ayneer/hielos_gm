package transactionfixture.finance.adapter.persistence;

import java.math.BigDecimal;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.relational.core.mapping.Table;

/**
 * Row of the sample table {@code finance_fixture.account}.
 */
@Table(schema = "finance_fixture", name = "account")
public record AccountRow(@Id Long id, BigDecimal balance, @Version Long version) {
}
