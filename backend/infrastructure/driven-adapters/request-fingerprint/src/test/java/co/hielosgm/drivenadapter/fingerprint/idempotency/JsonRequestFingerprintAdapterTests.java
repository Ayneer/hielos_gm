package co.hielosgm.drivenadapter.fingerprint.idempotency;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.security.NoSuchAlgorithmException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/**
 * NFR-DATA-003: the fingerprint tells a retry (equal data) from a different request (other data).
 */
class JsonRequestFingerprintAdapterTests {

    private JsonRequestFingerprintAdapter adapter;

    @BeforeEach
    void createAdapter() throws NoSuchAlgorithmException {
        adapter = new JsonRequestFingerprintAdapter(JsonMapper.builder().build());
    }

    record SaleData(String customer, BigDecimal amount) {
    }

    record ReorderedSaleData(BigDecimal amount, String customer) {
    }

    @Test
    @DisplayName("NFR-DATA-003: equal data gives the same SHA-256 fingerprint, in 64 hexadecimal characters")
    void equalDataSameFingerprint() {
        String first = adapter.fingerprint(new SaleData("Ana", new BigDecimal("12500.00")));

        assertThat(first).matches("[0-9a-f]{64}");
        assertThat(adapter.fingerprint(new SaleData("Ana", new BigDecimal("12500.00")))).isEqualTo(first);
    }

    @Test
    @DisplayName("NFR-DATA-003: different data gives a different fingerprint")
    void differentDataDifferentFingerprint() {
        assertThat(adapter.fingerprint(new SaleData("Ana", new BigDecimal("12500.00"))))
                .isNotEqualTo(adapter.fingerprint(new SaleData("Ana", new BigDecimal("12600.00"))));
    }

    @Test
    @DisplayName("NFR-DATA-003: the order of the fields and of the map entries does not change the fingerprint")
    void fieldOrderDoesNotMatter() {
        Map<String, Object> first = new LinkedHashMap<>();
        first.put("customer", "Ana");
        first.put("amount", "12500.00");
        Map<String, Object> second = new LinkedHashMap<>();
        second.put("amount", "12500.00");
        second.put("customer", "Ana");

        assertThat(adapter.fingerprint(first)).isEqualTo(adapter.fingerprint(second));
        assertThat(adapter.fingerprint(new SaleData("Ana", new BigDecimal("12500.00"))))
                .isEqualTo(adapter.fingerprint(new ReorderedSaleData(new BigDecimal("12500.00"), "Ana")));
    }
}
