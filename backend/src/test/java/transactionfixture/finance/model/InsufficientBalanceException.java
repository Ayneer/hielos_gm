package transactionfixture.finance.model;

/**
 * The account does not have enough money for a withdrawal.
 */
public class InsufficientBalanceException extends IllegalStateException {

    public InsufficientBalanceException(long accountId) {
        super("Account " + accountId + " does not have enough balance");
    }
}
