package co.hielosgm.usecase.audit.recordaudit;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * NFR-SEC-004: the audit of a created record keeps only its new values, and the audit of a change its
 * previous and new values; neither has a reason.
 */
class RecordAuditCommandTests {

    @Test
    @DisplayName("NFR-SEC-004: a creation has no previous values and no reason")
    void creation() {
        UUID actor = UUID.fromString("00000000-0000-0000-0000-0000000000a1");

        RecordAuditCommand command =
                RecordAuditCommand.forCreatedRecord("user", "42", "access.create", Map.of("status", "ACTIVE"), actor);

        assertThat(command).isEqualTo(new RecordAuditCommand("user", "42", "access.create", Map.of(),
                Map.of("status", "ACTIVE"), actor, null));
    }

    @Test
    @DisplayName("NFR-SEC-004: a change keeps the previous and the new values of the changed fields, without reason")
    void change() {
        UUID actor = UUID.fromString("00000000-0000-0000-0000-0000000000a1");

        RecordAuditCommand command = RecordAuditCommand.forChangedRecord("user", "42", "access.reset-password",
                Map.of("status", "PENDING_PASSWORD"), Map.of("status", "ACTIVE"), actor);

        assertThat(command).isEqualTo(new RecordAuditCommand("user", "42", "access.reset-password",
                Map.of("status", "PENDING_PASSWORD"), Map.of("status", "ACTIVE"), actor, null));
    }

    @Test
    @DisplayName("FR-CAT-004: the audit of a removed record keeps only its previous values, without reason")
    void removal() {
        UUID actor = UUID.fromString("00000000-0000-0000-0000-0000000000a1");

        RecordAuditCommand command = RecordAuditCommand.forDeletedRecord("measurement-unit", "7",
                "catalog.delete-measurement-unit", Map.of("name", "Libra"), actor);

        assertThat(command).isEqualTo(new RecordAuditCommand("measurement-unit", "7",
                "catalog.delete-measurement-unit", Map.of("name", "Libra"), Map.of(), actor, null));
    }
}
