package co.hielosgm.model.shared.value;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.regex.Pattern;

/**
 * NFR-DATA-005: the current time of the business and its dates in the fixed zone America/Bogota.
 *
 * <p>It only depends on Java. The clock is injected, so tests can fix it near midnight; the zone of
 * the clock and the default zone of the JVM are ignored. The API formats match the
 * {@code BusinessDate} and {@code Instant} schemas of {@code docs/openapi/hielos-gm.yaml}:
 * <ul>
 *   <li>a business date is written {@code yyyy-MM-dd} and read in America/Bogota;</li>
 *   <li>an instant always carries an explicit offset; this class writes it with the Bogota offset,
 *       for example {@code 2026-12-07T23:59:59-05:00}.</li>
 * </ul>
 * A business day starts at 00:00 in Bogota, and {@link #endOfDay(LocalDate)} is exclusive: it is the
 * start of the next day. Every invalid argument, including {@code null}, throws
 * {@link IllegalArgumentException}.
 *
 * @param clock the clock of the application; only its instant is used, not its zone
 */
public record BusinessTimeValue(Clock clock) {

    /** Zone of every business date. */
    public static final ZoneId ZONE = ZoneId.of("America/Bogota");

    /** Text format of an API instant: date, time with seconds, optional fraction and an offset. */
    private static final Pattern INSTANT_FORMAT =
            Pattern.compile("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}(\\.\\d{1,9})?(Z|[+-]\\d{2}:\\d{2})");

    /** Text format of an API business date. */
    private static final Pattern DATE_FORMAT = Pattern.compile("\\d{4}-\\d{2}-\\d{2}");

    /**
     * Creates the business time over the given clock.
     *
     * @throws IllegalArgumentException if the clock is missing
     */
    public BusinessTimeValue {
        requireArgument(clock, "clock");
    }

    /** Current instant of the clock. */
    public Instant now() {
        return clock.instant();
    }

    /** Current business date in America/Bogota. */
    public LocalDate today() {
        return businessDateOf(now());
    }

    /**
     * Keeps the instant when the event happened together with the current instant, when it is recorded.
     */
    public EventTimeValue captureEventTime(Instant effectiveAt) {
        return new EventTimeValue(requireArgument(effectiveAt, "effectiveAt"), now());
    }

    /** Business date of an instant in America/Bogota. */
    public static LocalDate businessDateOf(Instant instant) {
        return LocalDate.ofInstant(requireArgument(instant, "instant"), ZONE);
    }

    /** First instant of a business day: 00:00 in America/Bogota. */
    public static Instant startOfDay(LocalDate date) {
        return requireArgument(date, "date").atStartOfDay(ZONE).toInstant();
    }

    /** Exclusive end of a business day: the first instant of the next day. */
    public static Instant endOfDay(LocalDate date) {
        return startOfDay(requireArgument(date, "date").plusDays(1));
    }

    /** Writes an instant for the API with the Bogota offset. */
    public static String toApiString(Instant instant) {
        return requireArgument(instant, "instant").atZone(ZONE).toOffsetDateTime()
                .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
    }

    /** Writes a business date for the API as {@code yyyy-MM-dd}. */
    public static String toApiString(LocalDate date) {
        return requireArgument(date, "date").format(DateTimeFormatter.ISO_LOCAL_DATE);
    }

    /**
     * Reads an API instant; the offset is required, for example {@code 2026-12-07T23:59:59-05:00}.
     */
    public static Instant parseInstant(String text) {
        requireArgument(text, "text");
        if (!INSTANT_FORMAT.matcher(text).matches()) {
            throw new IllegalArgumentException("Invalid instant \"" + text
                    + "\": expected date, time with seconds and an offset, for example 2026-12-07T23:59:59-05:00");
        }
        try {
            return OffsetDateTime.parse(text, DateTimeFormatter.ISO_OFFSET_DATE_TIME).toInstant();
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException("Invalid instant \"" + text + "\"", exception);
        }
    }

    /** Reads an API business date written as {@code yyyy-MM-dd}. */
    public static LocalDate parseDate(String text) {
        requireArgument(text, "text");
        if (!DATE_FORMAT.matcher(text).matches()) {
            throw new IllegalArgumentException("Invalid business date \"" + text
                    + "\": expected yyyy-MM-dd, for example 2026-12-07");
        }
        try {
            return LocalDate.parse(text, DateTimeFormatter.ISO_LOCAL_DATE);
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException("Invalid business date \"" + text + "\"", exception);
        }
    }

    private static <T> T requireArgument(T value, String name) {
        if (value == null) {
            throw new IllegalArgumentException(name + " must not be null");
        }
        return value;
    }
}
