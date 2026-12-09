package transactionfixture.finance.usecase;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;
import transactionfixture.finance.model.Account;
import transactionfixture.finance.port.in.AccountResult;
import transactionfixture.finance.port.in.SettleSaleCommand;
import transactionfixture.finance.port.in.SettleSaleInPort;
import transactionfixture.finance.port.out.AccountRepositoryPort;
import transactionfixture.finance.port.out.CashMovementRepositoryPort;
import transactionfixture.finance.port.out.FinanceCheckpointPort;

/**
 * Records the cash movement and the new balance. Called from another module, it joins the
 * transaction that is already open.
 */
@Component
@Transactional
public class SettleSaleUseCase implements SettleSaleInPort {

    private final AccountRepositoryPort accounts;
    private final CashMovementRepositoryPort cashMovements;
    private final FinanceCheckpointPort checkpoint;

    public SettleSaleUseCase(AccountRepositoryPort accounts, CashMovementRepositoryPort cashMovements,
            FinanceCheckpointPort checkpoint) {
        this.accounts = accounts;
        this.cashMovements = cashMovements;
        this.checkpoint = checkpoint;
    }

    @Override
    public Mono<AccountResult> execute(SettleSaleCommand command) {
        return cashMovements.record(command.accountId(), command.amount())
                .then(checkpoint.reach(FinanceCheckpointPort.AFTER_CASH))
                .then(accounts.findForUpdate(command.accountId()))
                .flatMap(account -> accounts.save(account.add(command.amount())))
                .map(SettleSaleUseCase::toResult);
    }

    static AccountResult toResult(Account account) {
        return new AccountResult(account.id(), account.balance(), account.version());
    }
}
