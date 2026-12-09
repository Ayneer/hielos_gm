package conventionsfixture.valid.sales.port.in;

/**
 * Sample input port.
 */
public interface RegisterSaleInPort {

    SaleResult execute(RegisterSaleCommand command);
}
