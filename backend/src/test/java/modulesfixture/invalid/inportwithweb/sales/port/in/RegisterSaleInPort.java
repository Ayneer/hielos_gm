package modulesfixture.invalid.inportwithweb.sales.port.in;

import org.springframework.http.HttpStatus;

/**
 * An input port must not know HTTP.
 */
public interface RegisterSaleInPort {

    HttpStatus execute();
}
