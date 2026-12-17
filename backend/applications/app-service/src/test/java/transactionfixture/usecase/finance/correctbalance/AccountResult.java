package transactionfixture.usecase.finance.correctbalance;

import java.math.BigDecimal;
import transactionfixture.model.finance.entity.Account;

/**
 * Balance and version of an account after a change.
 */
public record AccountResult(long accountId, BigDecimal balance, long version) {

    /**
     * Builds the result from the saved account.
     */
    public static AccountResult of(Account account) {
        return new AccountResult(account.id(), account.balance(), account.version());
    }
}
