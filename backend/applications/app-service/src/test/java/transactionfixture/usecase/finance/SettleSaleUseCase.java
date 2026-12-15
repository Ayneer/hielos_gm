package transactionfixture.usecase.finance;

import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;
import transactionfixture.model.finance.entity.Account;
import transactionfixture.model.finance.gateways.repository.AccountRepository;
import transactionfixture.model.finance.gateways.repository.CashMovementRepository;
import transactionfixture.model.finance.gateways.service.FinanceCheckpointService;

/**
 * Records the cash movement and the new balance. Called from another module, it joins the
 * transaction that is already open.
 */
@Transactional
public class SettleSaleUseCase {

    private final AccountRepository accounts;
    private final CashMovementRepository cashMovements;
    private final FinanceCheckpointService checkpoint;

    public SettleSaleUseCase(AccountRepository accounts, CashMovementRepository cashMovements,
            FinanceCheckpointService checkpoint) {
        this.accounts = accounts;
        this.cashMovements = cashMovements;
        this.checkpoint = checkpoint;
    }

    public Mono<AccountResult> execute(SettleSaleCommand command) {
        return cashMovements.record(command.accountId(), command.amount())
                .then(checkpoint.reach(FinanceCheckpointService.AFTER_CASH))
                .then(accounts.findForUpdate(command.accountId()))
                .flatMap(account -> accounts.save(account.add(command.amount())))
                .map(SettleSaleUseCase::toResult);
    }

    static AccountResult toResult(Account account) {
        return new AccountResult(account.id(), account.balance(), account.version());
    }
}
