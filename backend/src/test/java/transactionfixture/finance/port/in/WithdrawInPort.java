package transactionfixture.finance.port.in;

import reactor.core.publisher.Mono;

/**
 * Takes money out of an account; the balance can never become negative.
 */
public interface WithdrawInPort {

    Mono<AccountResult> execute(WithdrawCommand command);
}
