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

    private final AccountRepository accountsRepository;
    private final CashMovementRepository cashMovementsRepository;
    private final FinanceCheckpointService checkpointService;

    public SettleSaleUseCase(AccountRepository accountsRepository, CashMovementRepository cashMovementsRepository,
            FinanceCheckpointService checkpointService) {
        this.accountsRepository = accountsRepository;
        this.cashMovementsRepository = cashMovementsRepository;
        this.checkpointService = checkpointService;
    }

    public Mono<AccountResult> execute(SettleSaleCommand command) {
        return cashMovementsRepository.record(command.accountId(), command.amount())
                .then(checkpointService.reach(FinanceCheckpointService.AFTER_CASH))
                .then(accountsRepository.findForUpdate(command.accountId()))
                .flatMap(account -> accountsRepository.save(account.add(command.amount())))
                .map(SettleSaleUseCase::toResult);
    }

    static AccountResult toResult(Account account) {
        return new AccountResult(account.id(), account.balance(), account.version());
    }
}
