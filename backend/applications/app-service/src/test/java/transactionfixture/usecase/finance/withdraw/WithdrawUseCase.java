package transactionfixture.usecase.finance.withdraw;

import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;
import transactionfixture.model.finance.exception.InsufficientBalanceException;
import transactionfixture.model.finance.gateways.repository.AccountRepository;
import transactionfixture.model.finance.gateways.repository.CashMovementRepository;
import transactionfixture.model.finance.gateways.service.FinanceCheckpointService;
import transactionfixture.usecase.finance.correctbalance.AccountResult;

/**
 * Locks the account row before reading the balance, so two withdrawals at the same time are
 * applied one after the other.
 */
@Transactional
public class WithdrawUseCase {

    private final AccountRepository accountsRepository;
    private final CashMovementRepository cashMovementsRepository;
    private final FinanceCheckpointService checkpointService;

    public WithdrawUseCase(AccountRepository accountsRepository, CashMovementRepository cashMovementsRepository,
            FinanceCheckpointService checkpointService) {
        this.accountsRepository = accountsRepository;
        this.cashMovementsRepository = cashMovementsRepository;
        this.checkpointService = checkpointService;
    }

    public Mono<AccountResult> execute(WithdrawCommand command) {
        return accountsRepository.findForUpdate(command.accountId())
                .flatMap(account -> checkpointService.reach(FinanceCheckpointService.AFTER_LOCK).thenReturn(account))
                .flatMap(account -> {
                    if (account.balance().compareTo(command.amount()) < 0) {
                        return Mono.error(new InsufficientBalanceException(account.id()));
                    }
                    return accountsRepository.save(account.add(command.amount().negate()));
                })
                .flatMap(saved -> cashMovementsRepository.record(saved.id(), command.amount().negate())
                        .thenReturn(saved))
                .map(AccountResult::of);
    }
}
