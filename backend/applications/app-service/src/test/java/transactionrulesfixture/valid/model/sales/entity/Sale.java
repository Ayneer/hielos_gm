package transactionrulesfixture.valid.model.sales.entity;

/**
 * Has its own method named block: only Mono and Flux calls are rejected.
 */
public record Sale(String code) {

    public Sale block() {
        return new Sale(code + "-blocked");
    }
}
