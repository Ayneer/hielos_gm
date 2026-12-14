package co.hielosgm.model.shared;

import java.time.Instant;
import java.time.LocalDate;

/**
 * NFR-DATA-005: when an event happened ({@code effectiveAt}) and when it was recorded in the
 * application ({@code recordedAt}).
 *
 * <p>Both instants are kept as given: a retroactive or a future effective instant is valid here, and
 * each requirement decides its own limits. Their business dates are read in America/Bogota.
 */
public record EventTime(Instant effectiveAt, Instant recordedAt) {

    /**
     * Requires both instants.
     */
    public EventTime {
        if (effectiveAt == null) {
            throw new IllegalArgumentException("effectiveAt must not be null");
        }
        if (recordedAt == null) {
            throw new IllegalArgumentException("recordedAt must not be null");
        }
    }

    /** Business date when the event happened. */
    public LocalDate effectiveDate() {
        return BusinessTime.businessDateOf(effectiveAt);
    }

    /** Business date when the event was recorded. */
    public LocalDate recordedDate() {
        return BusinessTime.businessDateOf(recordedAt);
    }
}
