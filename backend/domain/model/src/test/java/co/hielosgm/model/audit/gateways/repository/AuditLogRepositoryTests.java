package co.hielosgm.model.audit.gateways.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Method;
import java.util.Arrays;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * NFR-SEC-004: the audit log can only receive new events; nothing in the application can edit or
 * delete them.
 */
class AuditLogRepositoryTests {

    @Test
    @DisplayName("NFR-SEC-004: the audit gateway only appends events and has no way to edit or delete them")
    void onlyAppends() {
        assertThat(Arrays.stream(AuditLogRepository.class.getMethods()).map(Method::getName))
                .containsExactly("append");
    }
}
