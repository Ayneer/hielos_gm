package conventionsfixture.invalid.inportwithdefaultmethod.sales.port.in;

/**
 * Input port that adds a default method besides execute.
 */
public interface RegisterSaleInPort {

    void execute();

    default void executeTwice() {
        execute();
        execute();
    }
}
