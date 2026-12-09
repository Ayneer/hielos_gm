package transactionfixture.finance.usecase;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;
import transactionfixture.finance.model.InsufficientBalanceException;
import transactionfixture.finance.port.in.AccountResult;
import transactionfixture.finance.port.in.WithdrawCommand;
import transactionfixture.finance.port.in.WithdrawInPort;
import transactionfixture.finance.port.out.AccountRepositoryPort;
import transactionfixture.finance.port.out.CashMovementRepositoryPort;
import transactionfixture.finance.port.out.FinanceCheckpointPort;

/**
 * Locks the account row before reading the balance, so two withdrawals at the same time are
 * applied one after the other.
 */
@Component
@Transactional
public class WithdrawUseCase implements WithdrawInPort {

    private final AccountRepositoryPort accounts;
    private final CashMovementRepositoryPort cashMovements;
    private final FinanceCheckpointPort checkpoint;

    public WithdrawUseCase(AccountRepositoryPort accounts, CashMovementRepositoryPort cashMovements,
            FinanceCheckpointPort checkpoint) {
        this.accounts = accounts;
        this.cashMovements = cashMovements;
        this.checkpoint = checkpoint;
    }

    @Override
    public Mono<AccountResult> execute(WithdrawCommand command) {
        return accounts.findForUpdate(command.accountId())
                .flatMap(account -> checkpoint.reach(FinanceCheckpointPort.AFTER_LOCK).thenReturn(account))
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
