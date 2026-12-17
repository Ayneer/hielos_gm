package transactionfixture.usecase.finance.correctbalance;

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

    private final AccountRepository accountsRepository;
    private final CashMovementRepository cashMovementsRepository;

    public CorrectBalanceUseCase(AccountRepository accountsRepository, CashMovementRepository cashMovementsRepository) {
        this.accountsRepository = accountsRepository;
        this.cashMovementsRepository = cashMovementsRepository;
    }

    public Mono<AccountResult> execute(CorrectBalanceCommand command) {
        return accountsRepository.findById(command.accountId())
                .flatMap(stored -> cashMovementsRepository.record(stored.id(),
                        command.balance().subtract(stored.balance())))
                .then(Mono.defer(() -> accountsRepository.save(
                        new Account(command.accountId(), command.balance(), command.readVersion()))))
                .map(AccountResult::of);
    }
}
