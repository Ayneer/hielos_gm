package transactionfixture.finance.port.in;

import java.math.BigDecimal;

/**
 * Balance and version of an account after a change.
 */
public record AccountResult(long accountId, BigDecimal balance, long version) {
}
