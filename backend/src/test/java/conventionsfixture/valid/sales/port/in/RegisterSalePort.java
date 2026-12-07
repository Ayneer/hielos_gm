package conventionsfixture.valid.sales.port.in;

/**
 * Sample input port.
 */
public interface RegisterSalePort {

    SaleResult register(RegisterSaleCommand command);
}
