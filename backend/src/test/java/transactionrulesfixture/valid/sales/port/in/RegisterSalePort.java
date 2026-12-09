package transactionrulesfixture.valid.sales.port.in;

import reactor.core.publisher.Mono;

/**
 * Input port of the sample use case.
 */
public interface RegisterSalePort {

    Mono<String> register(String code);
}
