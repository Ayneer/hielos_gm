package co.hielosgm.model.shared.value;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * NFR-DATA-005: an event keeps its effective instant and its recorded instant.
 */
class EventTimeValueTests {

    @Test
    @DisplayName("NFR-DATA-005: an event keeps the effective and the recorded instant apart")
    void keepsBothInstants() {
        Instant effectiveAt = Instant.parse("2026-12-08T04:59:59Z");
        Instant recordedAt = Instant.parse("2026-12-08T05:00:00Z");

        EventTimeValue event = new EventTimeValue(effectiveAt, recordedAt);

        assertThat(event.effectiveAt()).isEqualTo(effectiveAt);
        assertThat(event.recordedAt()).isEqualTo(recordedAt);
        assertThat(event.effectiveDate()).isEqualTo(LocalDate.parse("2026-12-07"));
        assertThat(event.recordedDate()).isEqualTo(LocalDate.parse("2026-12-08"));
    }

    @Test
    @DisplayName("NFR-DATA-005: an effective instant after the recorded instant is kept as given")
    void keepsFutureEffectiveInstant() {
        Instant effectiveAt = Instant.parse("2026-12-20T15:00:00Z");
        Instant recordedAt = Instant.parse("2026-12-08T15:00:00Z");

        assertThat(new EventTimeValue(effectiveAt, recordedAt).effectiveAt()).isEqualTo(effectiveAt);
    }

    @Test
    @DisplayName("NFR-DATA-005: an event needs both instants")
    void rejectsNulls() {
        Instant instant = Instant.parse("2026-12-08T15:00:00Z");

        assertThatThrownBy(() -> new EventTimeValue(null, instant)).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("effectiveAt");
        assertThatThrownBy(() -> new EventTimeValue(instant, null)).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("recordedAt");
    }
}
