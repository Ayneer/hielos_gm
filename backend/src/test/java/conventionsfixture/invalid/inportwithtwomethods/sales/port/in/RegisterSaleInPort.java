package conventionsfixture.invalid.inportwithtwomethods.sales.port.in;

/**
 * Input port with a second method besides execute.
 */
public interface RegisterSaleInPort {

    void execute();

    void cancel();
}
