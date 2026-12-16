package co.hielosgm.model.shared.value;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.yaml.snakeyaml.Yaml;

/**
 * NFR-DATA-005: business dates and day limits follow America/Bogota with an injectable clock, and
 * the API formats match the BusinessDate and Instant schemas of the OpenAPI contract.
 */
class BusinessTimeValueTests {

    private static final Path OPENAPI = Path.of("..", "docs", "openapi", "hielos-gm.yaml");

    private static BusinessTimeValue at(String instant) {
        return new BusinessTimeValue(Clock.fixed(Instant.parse(instant), ZoneOffset.UTC));
    }

    @Test
    @DisplayName("NFR-DATA-005: the business zone is America/Bogota")
    void zoneIsBogota() {
        assertThat(BusinessTimeValue.ZONE).isEqualTo(ZoneId.of("America/Bogota"));
    }

    @ParameterizedTest(name = "{0} is the business date {1}")
    @CsvSource({
        "2026-12-08T04:59:59.999Z, 2026-12-07",
        "2026-12-08T05:00:00Z, 2026-12-08",
        "2026-12-01T04:59:59Z, 2026-11-30",
        "2026-12-01T05:00:00Z, 2026-12-01",
        "2027-01-01T04:59:59Z, 2026-12-31",
        "2027-01-01T05:00:00Z, 2027-01-01",
        "2028-03-01T04:59:59Z, 2028-02-29"
    })
    @DisplayName("NFR-DATA-005: the business date of an instant changes at midnight in Bogota, not in UTC")
    void businessDateChangesAtBogotaMidnight(String instant, String expected) {
        assertThat(BusinessTimeValue.businessDateOf(Instant.parse(instant))).isEqualTo(LocalDate.parse(expected));
    }

    @Test
    @DisplayName("NFR-DATA-005: now and today come from the injected clock")
    void nowAndTodayComeFromClock() {
        BusinessTimeValue beforeMidnight = at("2026-12-08T04:59:59Z");
        BusinessTimeValue atMidnight = at("2026-12-08T05:00:00Z");

        assertThat(beforeMidnight.now()).isEqualTo(Instant.parse("2026-12-08T04:59:59Z"));
        assertThat(beforeMidnight.today()).isEqualTo(LocalDate.parse("2026-12-07"));
        assertThat(atMidnight.today()).isEqualTo(LocalDate.parse("2026-12-08"));
    }

    @Test
    @DisplayName("NFR-DATA-005: today ignores the zone of the injected clock")
    void todayIgnoresClockZone() {
        Instant instant = Instant.parse("2026-12-08T03:00:00Z");
        BusinessTimeValue tokyoClock = new BusinessTimeValue(Clock.fixed(instant, ZoneId.of("Asia/Tokyo")));

        assertThat(tokyoClock.today()).isEqualTo(LocalDate.parse("2026-12-07"));
    }

    @Test
    @DisplayName("NFR-DATA-005: the result does not depend on the default zone of the JVM")
    void ignoresJvmDefaultZone() {
        TimeZone original = TimeZone.getDefault();
        try {
            for (String zone : List.of("Asia/Tokyo", "America/Los_Angeles", "UTC")) {
                TimeZone.setDefault(TimeZone.getTimeZone(zone));
                assertThat(TimeZone.getDefault().getID()).isEqualTo(zone);

                BusinessTimeValue time = at("2026-12-08T04:59:59Z");
                assertThat(time.today()).isEqualTo(LocalDate.parse("2026-12-07"));
                assertThat(BusinessTimeValue.startOfDay(LocalDate.parse("2026-12-07")))
                        .isEqualTo(Instant.parse("2026-12-07T05:00:00Z"));
                assertThat(BusinessTimeValue.toApiString(Instant.parse("2026-12-08T04:59:59Z")))
                        .isEqualTo("2026-12-07T23:59:59-05:00");
            }
        } finally {
            TimeZone.setDefault(original);
        }
        assertThat(TimeZone.getDefault()).isEqualTo(original);
    }

    @Test
    @DisplayName("NFR-DATA-005: a business day starts at 00:00 in Bogota and ends where the next one starts")
    void dayLimits() {
        LocalDate day = LocalDate.parse("2026-12-31");

        assertThat(BusinessTimeValue.startOfDay(day)).isEqualTo(Instant.parse("2026-12-31T05:00:00Z"));
        assertThat(BusinessTimeValue.endOfDay(day)).isEqualTo(Instant.parse("2027-01-01T05:00:00Z"));
        assertThat(BusinessTimeValue.endOfDay(day)).isEqualTo(BusinessTimeValue.startOfDay(day.plusDays(1)));
    }

    @Test
    @DisplayName("NFR-DATA-005: the last instant before midnight belongs to the day and midnight to the next")
    void dayLimitsAroundMidnight() {
        LocalDate day = LocalDate.parse("2026-12-07");
        Instant lastInstant = BusinessTimeValue.endOfDay(day).minusNanos(1);

        assertThat(BusinessTimeValue.businessDateOf(lastInstant)).isEqualTo(day);
        assertThat(BusinessTimeValue.businessDateOf(BusinessTimeValue.endOfDay(day))).isEqualTo(day.plusDays(1));
        assertThat(BusinessTimeValue.businessDateOf(BusinessTimeValue.startOfDay(day))).isEqualTo(day);
    }

    @ParameterizedTest(name = "{0} is written as {1}")
    @CsvSource({
        "2026-12-08T04:59:59Z, 2026-12-07T23:59:59-05:00",
        "2026-12-08T05:00:00Z, 2026-12-08T00:00:00-05:00",
        "2026-12-08T05:00:00.250Z, 2026-12-08T00:00:00.25-05:00"
    })
    @DisplayName("NFR-DATA-005: instants are written for the API with the Bogota offset")
    void writesApiInstant(String instant, String expected) {
        assertThat(BusinessTimeValue.toApiString(Instant.parse(instant))).isEqualTo(expected);
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({
        "2026-12-07T23:59:59-05:00, 2026-12-08T04:59:59Z",
        "2026-12-08T04:59:59Z, 2026-12-08T04:59:59Z",
        "2026-12-08T13:59:59+09:00, 2026-12-08T04:59:59Z"
    })
    @DisplayName("NFR-DATA-005: instants from the API keep their moment whatever offset they carry")
    void readsApiInstant(String text, String expected) {
        assertThat(BusinessTimeValue.parseInstant(text)).isEqualTo(Instant.parse(expected));
    }

    @ParameterizedTest(name = "\"{0}\"")
    @ValueSource(strings = {"2026-12-07T23:59:59", "2026-12-07", "", "yesterday", "2026-13-01T00:00:00Z"})
    @DisplayName("NFR-DATA-005: an instant without an explicit offset is rejected")
    void rejectsInstantWithoutOffset(String text) {
        assertThatThrownBy(() -> BusinessTimeValue.parseInstant(text)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("NFR-DATA-005: business dates are read and written as yyyy-MM-dd")
    void readsAndWritesBusinessDate() {
        assertThat(BusinessTimeValue.parseDate("2028-02-29")).isEqualTo(LocalDate.parse("2028-02-29"));
        assertThat(BusinessTimeValue.toApiString(LocalDate.parse("2026-01-05"))).isEqualTo("2026-01-05");
    }

    @ParameterizedTest(name = "\"{0}\"")
    @ValueSource(strings = {"2026-02-29", "2026-12-7", "07/12/2026", "2026-12-07T00:00:00-05:00", ""})
    @DisplayName("NFR-DATA-005: an invalid business date is rejected")
    void rejectsInvalidBusinessDate(String text) {
        assertThatThrownBy(() -> BusinessTimeValue.parseDate(text)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("NFR-DATA-005: capture keeps a retroactive effective instant and records the clock instant")
    void captureKeepsBothInstants() {
        BusinessTimeValue time = at("2026-12-08T15:30:00Z");
        Instant effectiveAt = Instant.parse("2026-11-30T22:00:00Z");

        EventTimeValue event = time.captureEventTime(effectiveAt);

        assertThat(event.effectiveAt()).isEqualTo(effectiveAt);
        assertThat(event.recordedAt()).isEqualTo(Instant.parse("2026-12-08T15:30:00Z"));
        assertThat(event.effectiveDate()).isEqualTo(LocalDate.parse("2026-11-30"));
        assertThat(event.recordedDate()).isEqualTo(LocalDate.parse("2026-12-08"));
    }

    @Test
    @DisplayName("NFR-DATA-005: null arguments are rejected")
    void rejectsNulls() {
        BusinessTimeValue time = at("2026-12-08T15:30:00Z");

        assertThatThrownBy(() -> new BusinessTimeValue(null)).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("clock");
        assertThatThrownBy(() -> time.captureEventTime(null)).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("effectiveAt");
        assertThatThrownBy(() -> BusinessTimeValue.businessDateOf(null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> BusinessTimeValue.startOfDay(null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> BusinessTimeValue.endOfDay(null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> BusinessTimeValue.toApiString((Instant) null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> BusinessTimeValue.toApiString((LocalDate) null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> BusinessTimeValue.parseInstant(null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> BusinessTimeValue.parseDate(null)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("NFR-DATA-005: the OpenAPI BusinessDate schema accepts the written business dates")
    void openApiBusinessDateMatchesCode() throws IOException {
        Map<String, Object> schema = schema("BusinessDate");
        Pattern pattern = Pattern.compile((String) schema.get("pattern"));

        assertThat(schema.get("type")).isEqualTo("string");
        assertThat(schema.get("format")).isEqualTo("date");
        assertThat((String) schema.get("description")).contains("America/Bogota");
        assertThat(pattern.matcher(BusinessTimeValue.toApiString(LocalDate.parse("2026-12-07"))).matches()).isTrue();
        assertThat(pattern.matcher("2026-12-07T00:00:00-05:00").matches()).isFalse();
    }

    @Test
    @DisplayName("NFR-DATA-005: the OpenAPI Instant schema requires an offset and accepts the written instants")
    void openApiInstantMatchesCode() throws IOException {
        Map<String, Object> schema = schema("Instant");
        Pattern pattern = Pattern.compile((String) schema.get("pattern"));

        assertThat(schema.get("type")).isEqualTo("string");
        assertThat(schema.get("format")).isEqualTo("date-time");
        assertThat((String) schema.get("description")).contains("America/Bogota").contains("-05:00");
        for (String instant : List.of("2026-12-08T04:59:59Z", "2026-12-08T05:00:00.250Z")) {
            assertThat(pattern.matcher(BusinessTimeValue.toApiString(Instant.parse(instant))).matches()).isTrue();
        }
        assertThat(pattern.matcher("2026-12-08T04:59:59Z").matches()).isTrue();
        assertThat(pattern.matcher("2026-12-07T23:59:59").matches()).isFalse();
        assertThat(pattern.matcher("2026-12-07").matches()).isFalse();
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> schema(String name) throws IOException {
        try (Reader reader = Files.newBufferedReader(OPENAPI, StandardCharsets.UTF_8)) {
            Map<String, Object> document = new Yaml().load(reader);
            Map<String, Object> components = (Map<String, Object>) document.get("components");
            Map<String, Object> schemas = (Map<String, Object>) components.get("schemas");
            return (Map<String, Object>) schemas.get(name);
        }
    }
}
