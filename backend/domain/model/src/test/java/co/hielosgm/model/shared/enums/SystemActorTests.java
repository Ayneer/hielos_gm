package co.hielosgm.model.shared.enums;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * FR-ACC-009: the actions of the application itself are audited with a fixed actor.
 */
class SystemActorTests {

    @Test
    @DisplayName("FR-ACC-009: the system actor is the nil UUID, which no user gets")
    void isTheNilUuid() {
        assertThat(SystemActor.APPLICATION.id()).isEqualTo(UUID.fromString("00000000-0000-0000-0000-000000000000"));
    }
}
