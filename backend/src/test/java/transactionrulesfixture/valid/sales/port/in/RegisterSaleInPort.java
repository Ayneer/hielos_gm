package transactionrulesfixture.valid.sales.port.in;

import reactor.core.publisher.Mono;

/**
 * Input port of the sample use case.
 */
public interface RegisterSaleInPort {

    Mono<String> execute(String code);
}
