package co.hielosgm.usecase.audit;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * NFR-SEC-004: the audit of a created record keeps only its new values, without previous values or
 * reason.
 */
class RecordAuditCommandTests {

    @Test
    @DisplayName("NFR-SEC-004: a creation has no previous values and no reason")
    void creation() {
        UUID actor = UUID.fromString("00000000-0000-0000-0000-0000000000a1");

        RecordAuditCommand command =
                RecordAuditCommand.creation("user", "42", "access.create", Map.of("status", "ACTIVE"), actor);

        assertThat(command).isEqualTo(new RecordAuditCommand("user", "42", "access.create", Map.of(),
                Map.of("status", "ACTIVE"), actor, null));
    }
}
