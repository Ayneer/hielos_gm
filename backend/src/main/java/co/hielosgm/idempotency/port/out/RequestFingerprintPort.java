package co.hielosgm.idempotency.port.out;

/**
 * NFR-DATA-003: computes the fingerprint of the data of a request.
 */
public interface RequestFingerprintPort {

    /**
     * Returns the same text for equal data and a different one for different data.
     */
    String fingerprint(Object request);
}
