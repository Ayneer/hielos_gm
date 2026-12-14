package co.hielosgm.config;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.spi.LoggingEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * NFR-SEC-001: the log message converter hides the value of any field whose name contains
 * "password", as a safety net for messages that print a request by mistake.
 */
class SensitiveDataMaskingConverterTests {

    private static final String SECRET = "S3cret-Value!";

    @ParameterizedTest(name = "NFR-SEC-001: {0}")
    @CsvSource(delimiter = '|', textBlock = """
            a key=value pair | login password=S3cret-Value! ok | login password=*** ok
            a key: value pair | password: S3cret-Value! | password: ***
            a field of a record | Login[email=a@b.co, password=S3cret-Value!] | Login[email=a@b.co, password=***]
            a field whose name contains it | newPassword=S3cret-Value!&next=1 | newPassword=***&next=1
            a field in capital letters | PASSWORD=S3cret-Value! | PASSWORD=***
            a JSON field | {"password":"S3cret-Value!","email":"a@b.co"} | {"password":"***","email":"a@b.co"}
            a JSON field with spaces | { "currentPassword" : "S3cret-Value!" } | { "currentPassword" : "***" }
            a JSON value with escaped quotes | {"password":"S3\\"cret"} | {"password":"***"}
            two fields in one message | password=S3cret, passwordCheck=S3cret | password=***, passwordCheck=***
            """)
    void masksPasswordFields(String description, String message, String expected) {
        assertThat(SensitiveDataMaskingConverter.mask(message)).isEqualTo(expected).doesNotContain("S3cret");
    }

    @Test
    @DisplayName("NFR-SEC-001: a message without passwords is left as it is")
    void leavesOtherMessages() {
        String message = "Sale 42 registered for customer=Ana, amount=12500.00";

        assertThat(SensitiveDataMaskingConverter.mask(message)).isEqualTo(message);
        assertThat(SensitiveDataMaskingConverter.mask("the password was changed"))
                .isEqualTo("the password was changed");
    }

    @Test
    @DisplayName("NFR-SEC-001: an event without message stays without message")
    void keepsMissingMessage() {
        assertThat(SensitiveDataMaskingConverter.mask(null)).isNull();
    }

    @Test
    @DisplayName("NFR-SEC-001: the converter masks the formatted message of a log event, arguments included")
    void convertsLogEvents() {
        LoggerContext context = new LoggerContext();
        LoggingEvent event = new LoggingEvent(SensitiveDataMaskingConverterTests.class.getName(),
                context.getLogger("test"), Level.INFO, "login {} password={}", null,
                new Object[] {"admin@hielosgm.co", SECRET});
        SensitiveDataMaskingConverter converter = new SensitiveDataMaskingConverter();

        assertThat(converter.convert(event)).isEqualTo("login admin@hielosgm.co password=***");
    }
}
