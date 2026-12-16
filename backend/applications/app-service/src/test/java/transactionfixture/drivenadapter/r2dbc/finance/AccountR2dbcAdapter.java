package transactionfixture.drivenadapter.r2dbc.finance;

import java.math.BigDecimal;
import org.springframework.data.r2dbc.core.R2dbcEntityTemplate;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import transactionfixture.model.finance.entity.Account;
import transactionfixture.model.finance.gateways.repository.AccountRepository;

/**
 * Accounts with R2DBC. The save uses the column {@code version}: a row changed by someone else is
 * not overwritten and the save fails with an optimistic locking error.
 */
@Component
public class AccountR2dbcAdapter implements AccountRepository {

    private static final String SELECT = "SELECT id, balance, version FROM finance_fixture.account WHERE id = :id";

    private final DatabaseClient client;
    private final R2dbcEntityTemplate template;

    public AccountR2dbcAdapter(DatabaseClient client, R2dbcEntityTemplate template) {
        this.client = client;
        this.template = template;
    }

    @Override
    public Mono<Account> findForUpdate(long accountId) {
        return read(SELECT + " FOR UPDATE", accountId);
    }

    @Override
    public Mono<Account> findById(long accountId) {
        return read(SELECT, accountId);
    }

    @Override
    public Mono<Account> save(Account account) {
        return template.update(new AccountRow(account.id(), account.balance(), account.version()))
                .map(row -> new Account(row.id(), row.balance(), row.version()));
    }

    private Mono<Account> read(String sql, long accountId) {
        return client.sql(sql)
                .bind("id", accountId)
                .map((row, metadata) -> new Account(row.get("id", Long.class), row.get("balance", BigDecimal.class),
                        row.get("version", Long.class)))
                .one();
    }
}
