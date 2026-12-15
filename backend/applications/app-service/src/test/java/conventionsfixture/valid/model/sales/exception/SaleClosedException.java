package conventionsfixture.valid.model.sales.exception;

/**
 * Sample exception of the model: the only kind of class allowed in it.
 */
public class SaleClosedException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the error.
     */
    public SaleClosedException(String id) {
        super("The sale " + id + " is closed");
    }
}
