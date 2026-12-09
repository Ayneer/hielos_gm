package transactionfixture.finance.usecase;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;
import transactionfixture.finance.model.Account;
import transactionfixture.finance.port.in.AccountResult;
import transactionfixture.finance.port.in.CorrectBalanceCommand;
import transactionfixture.finance.port.in.CorrectBalanceInPort;
import transactionfixture.finance.port.out.AccountRepositoryPort;
import transactionfixture.finance.port.out.CashMovementRepositoryPort;

/**
 * Records the difference as a cash movement and saves the balance with the version the user read.
 * If someone changed the account in between, the save is rejected and the movement is undone.
 */
@Component
@Transactional
public class CorrectBalanceUseCase implements CorrectBalanceInPort {

    private final AccountRepositoryPort accounts;
    private final CashMovementRepositoryPort cashMovements;

    public CorrectBalanceUseCase(AccountRepositoryPort accounts, CashMovementRepositoryPort cashMovements) {
        this.accounts = accounts;
        this.cashMovements = cashMovements;
    }

    @Override
    public Mono<AccountResult> execute(CorrectBalanceCommand command) {
        return accounts.find(command.accountId())
                .flatMap(stored -> cashMovements.record(stored.id(), command.balance().subtract(stored.balance())))
                .then(Mono.defer(() -> accounts.save(
                        new Account(command.accountId(), command.balance(), command.readVersion()))))
                .map(SettleSaleUseCase::toResult);
    }
}
