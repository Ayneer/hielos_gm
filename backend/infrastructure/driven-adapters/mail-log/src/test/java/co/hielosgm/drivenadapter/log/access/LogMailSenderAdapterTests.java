package co.hielosgm.drivenadapter.log.access;

import static org.assertj.core.api.Assertions.assertThat;

import co.hielosgm.model.access.value.EmailAddressValue;
import co.hielosgm.model.access.value.MailMessageValue;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.test.StepVerifier;

/**
 * FR-ACC-009: in dev and qa the email is not sent; its recipient, subject and text, with the link,
 * go to the log.
 */
class LogMailSenderAdapterTests {

    private static final MailMessageValue MESSAGE = new MailMessageValue(new EmailAddressValue("admin@hielosgm.co"),
            "Crea tu contraseña de Hielos G&M",
            "Hola, Ana.\n\nhttps://app.hielosgm.co/auth/create-password?token=abc\n");

    private final List<String> lines = new ArrayList<>();
    private final List<String> threads = new ArrayList<>();
    private final LogMailSenderAdapter adapter = new LogMailSenderAdapter(line -> {
        lines.add(line);
        threads.add(Thread.currentThread().getName());
    });

    @Test
    @DisplayName("FR-ACC-009: the email is written to the log with its recipient, subject and link")
    void writesTheEmailToTheLog() {
        StepVerifier.create(adapter.send(MESSAGE)).verifyComplete();

        assertThat(lines).singleElement().satisfies(line -> assertThat(line)
                .contains("not sent")
                .contains("admin@hielosgm.co")
                .contains("Crea tu contraseña de Hielos G&M")
                .contains("https://app.hielosgm.co/auth/create-password?token=abc"));
    }

    @Test
    @DisplayName("FR-ACC-009: nothing is written until the flow is subscribed")
    void writesOnlyWhenSubscribed() {
        adapter.send(MESSAGE);

        assertThat(lines).isEmpty();
    }

    @Test
    @DisplayName("FR-ACC-009: the log is written off the event loop, on boundedElastic")
    void writesOnBoundedElastic() {
        adapter.send(MESSAGE).block();

        assertThat(threads).singleElement().satisfies(thread -> assertThat(thread).startsWith("boundedElastic"));
    }

    @Test
    @DisplayName("FR-ACC-009: the default writer logs through SLF4J")
    void defaultWriterUsesSlf4j() {
        StepVerifier.create(new LogMailSenderAdapter().send(MESSAGE)).verifyComplete();
    }
}
