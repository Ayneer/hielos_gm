package co.hielosgm.model.idempotency.gateways;

/**
 * NFR-DATA-003: computes the fingerprint of the data of a request.
 */
public interface RequestFingerprintGateway {

    /**
     * Returns the same text for equal data and a different one for different data.
     */
    String fingerprint(Object request);
}
