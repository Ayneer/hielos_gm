package transactionfixture.usecase.finance;

import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;
import transactionfixture.model.finance.exception.InsufficientBalanceException;
import transactionfixture.model.finance.gateways.repository.AccountRepository;
import transactionfixture.model.finance.gateways.repository.CashMovementRepository;
import transactionfixture.model.finance.gateways.service.FinanceCheckpointService;

/**
 * Locks the account row before reading the balance, so two withdrawals at the same time are
 * applied one after the other.
 */
@Transactional
public class WithdrawUseCase {

    private final AccountRepository accounts;
    private final CashMovementRepository cashMovements;
    private final FinanceCheckpointService checkpoint;

    public WithdrawUseCase(AccountRepository accounts, CashMovementRepository cashMovements,
            FinanceCheckpointService checkpoint) {
        this.accounts = accounts;
        this.cashMovements = cashMovements;
        this.checkpoint = checkpoint;
    }

    public Mono<AccountResult> execute(WithdrawCommand command) {
        return accounts.findForUpdate(command.accountId())
                .flatMap(account -> checkpoint.reach(FinanceCheckpointService.AFTER_LOCK).thenReturn(account))
                .flatMap(account -> {
                    if (account.balance().compareTo(command.amount()) < 0) {
                        return Mono.error(new InsufficientBalanceException(account.id()));
                    }
                    return accounts.save(account.add(command.amount().negate()));
                })
                .flatMap(saved -> cashMovements.record(saved.id(), command.amount().negate()).thenReturn(saved))
                .map(SettleSaleUseCase::toResult);
    }
}
