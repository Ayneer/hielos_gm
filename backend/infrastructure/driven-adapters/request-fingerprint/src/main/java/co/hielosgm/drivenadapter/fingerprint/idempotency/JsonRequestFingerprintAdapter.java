package co.hielosgm.drivenadapter.fingerprint.idempotency;

import co.hielosgm.model.idempotency.gateways.service.RequestFingerprintService;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import org.springframework.stereotype.Component;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * NFR-DATA-003: the fingerprint of a request is the SHA-256, in hexadecimal, of its data written as
 * JSON with the fields and map entries sorted by name, so that the same data always gives the same
 * text.
 */
@Component
public class JsonRequestFingerprintAdapter implements RequestFingerprintService {

    private final JsonMapper canonicalMapper;
    private final MessageDigest sha256;

    /**
     * Prepares the canonical JSON writer and the SHA-256 digest, which every Java runtime provides.
     */
    public JsonRequestFingerprintAdapter(JsonMapper jsonMapper) throws NoSuchAlgorithmException {
        this.sha256 = MessageDigest.getInstance("SHA-256");
        this.canonicalMapper = jsonMapper.rebuild()
                .enable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY)
                .disable(MapperFeature.SORT_CREATOR_PROPERTIES_FIRST)
                .enable(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS)
                .build();
    }

    @Override
    public String fingerprint(Object request) {
        byte[] json = canonicalMapper.writeValueAsBytes(request);
        byte[] hash;
        // A MessageDigest is not thread safe; hashing a request is short and never waits for I/O.
        synchronized (sha256) {
            hash = sha256.digest(json);
        }
        return HexFormat.of().formatHex(hash);
    }
}
