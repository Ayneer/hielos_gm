package transactionfixture.model.finance.entity;

import java.math.BigDecimal;

/**
 * Sample cash account with its balance and the version used for optimistic locking.
 */
public record Account(long id, BigDecimal balance, long version) {

    /** Returns the account with the amount added to its balance (negative to take money out). */
    public Account add(BigDecimal amount) {
        return new Account(id, balance.add(amount), version);
    }
}
