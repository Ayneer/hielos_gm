package co.hielosgm.config;

import ch.qos.logback.classic.pattern.MessageConverter;
import ch.qos.logback.classic.spi.ILoggingEvent;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * NFR-SEC-001: log message converter that hides the value of every field whose name contains
 * "password", in the forms {@code name=value}, {@code name: value} and {@code "name":"value"}.
 *
 * <p>It is a safety net registered in logback-spring.xml for the words {@code %m}, {@code %msg} and
 * {@code %message}: the first protection is never to log a password, and {@code RawPasswordValue} already
 * prints itself masked. It does not mask exception stack traces.
 */
public class SensitiveDataMaskingConverter extends MessageConverter {

    /** Text that replaces a hidden value. */
    static final String MASK = "***";

    private static final String KEY_WORD = "password";
    private static final String KEY = "\\w*(?i:" + KEY_WORD + ")\\w*";
    private static final Pattern QUOTED_FIELD =
            Pattern.compile("(\"" + KEY + "\"\\s*:\\s*)\"(?:[^\"\\\\]|\\\\.)*\"");
    private static final Pattern PLAIN_FIELD =
            Pattern.compile("(\\b" + KEY + "\\s*[=:]\\s*)[^\\s,;&)}\\]\"]+");

    @Override
    public String convert(ILoggingEvent event) {
        return mask(super.convert(event));
    }

    /**
     * Returns the message with the value of every password field replaced by {@value #MASK}.
     */
    static String mask(String message) {
        if (message == null || !message.toLowerCase(Locale.ROOT).contains(KEY_WORD)) {
            return message;
        }
        String quotedMasked = QUOTED_FIELD.matcher(message).replaceAll("$1\"" + MASK + "\"");
        return PLAIN_FIELD.matcher(quotedMasked).replaceAll("$1" + MASK);
    }
}
