package co.hielosgm.config;

import co.hielosgm.drivenadapter.log.access.LogMailSenderAdapter;
import co.hielosgm.model.access.gateways.service.MailSenderService;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * FR-ACC-009: chooses how the emails go out by the property {@code app.mail.mode} of the environment
 * (ADR-001, section 6; ADR-006).
 *
 * <p>{@code log} writes each email to the log and sends nothing: always in {@code dev}, and in
 * {@code qa} while there is no mail service. {@code smtp} is the real delivery of {@code pdn}; it is
 * not implemented while no mail provider is chosen, so {@code pdn} does not start yet. Any other mode
 * also stops the start, so a link is never lost without notice.
 */
@Configuration(proxyBeanMethods = false)
public class MailConfiguration {

    /** Mode that writes the emails to the log. */
    static final String LOG = "log";
    /** Mode that sends real emails; it arrives with the deployment ADR. */
    static final String SMTP = "smtp";

    /**
     * Returns the mail sender of the mode.
     *
     * @throws IllegalStateException if the mode is missing, unknown or not implemented yet
     */
    @Bean
    MailSenderService mailSender(@Value("${app.mail.mode:}") String mode) {
        String chosen = mode == null ? "" : mode.strip().toLowerCase(Locale.ROOT);
        return switch (chosen) {
            case LOG -> new LogMailSenderAdapter();
            case SMTP -> throw new IllegalStateException("The mail mode smtp is not implemented yet: no mail provider"
                    + " is chosen (deployment ADR). Use MAIL_MODE=log outside pdn.");
            default -> throw new IllegalStateException("Unknown mail mode '" + chosen
                    + "': set app.mail.mode (variable MAIL_MODE) to log or smtp.");
        };
    }
}
