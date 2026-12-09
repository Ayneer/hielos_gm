package transactionfixture.finance.port.in;

import reactor.core.publisher.Mono;

/**
 * Sets the balance of an account that the user read with a given version.
 */
public interface CorrectBalanceInPort {

    Mono<AccountResult> execute(CorrectBalanceCommand command);
}
