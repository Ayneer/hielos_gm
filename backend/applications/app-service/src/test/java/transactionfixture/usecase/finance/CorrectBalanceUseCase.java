package transactionfixture.usecase.finance;

import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;
import transactionfixture.model.finance.entity.Account;
import transactionfixture.model.finance.gateways.repository.AccountRepository;
import transactionfixture.model.finance.gateways.repository.CashMovementRepository;

/**
 * Records the difference as a cash movement and saves the balance with the version the user read.
 * If someone changed the account in between, the save is rejected and the movement is undone.
 */
@Transactional
public class CorrectBalanceUseCase {

    private final AccountRepository accounts;
    private final CashMovementRepository cashMovements;

    public CorrectBalanceUseCase(AccountRepository accounts, CashMovementRepository cashMovements) {
        this.accounts = accounts;
        this.cashMovements = cashMovements;
    }

    public Mono<AccountResult> execute(CorrectBalanceCommand command) {
        return accounts.find(command.accountId())
                .flatMap(stored -> cashMovements.record(stored.id(), command.balance().subtract(stored.balance())))
                .then(Mono.defer(() -> accounts.save(
                        new Account(command.accountId(), command.balance(), command.readVersion()))))
                .map(SettleSaleUseCase::toResult);
    }
}
