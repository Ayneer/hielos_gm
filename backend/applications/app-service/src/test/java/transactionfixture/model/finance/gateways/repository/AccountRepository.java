package transactionfixture.model.finance.gateways.repository;

import reactor.core.publisher.Mono;
import transactionfixture.model.finance.entity.Account;

/**
 * Reads and saves accounts.
 */
public interface AccountRepository {

    /** Reads the account and locks its row until the transaction ends. */
    Mono<Account> findForUpdate(long accountId);

    /** Reads the account without locking it. */
    Mono<Account> findById(long accountId);

    /** Saves the account if its version is still the stored one; the result has the next version. */
    Mono<Account> save(Account account);
}
