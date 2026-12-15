package co.hielosgm.drivenadapter.log.access;

import co.hielosgm.model.access.value.MailMessageValue;
import co.hielosgm.model.access.gateways.service.MailSenderService;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

/**
 * FR-ACC-009: the mail sender of the environments without a mail service (ADR-001, section 6): it
 * sends nothing and writes the recipient, the subject and the text of each email, links included, in
 * the log of the backend, where the team opens the link by hand.
 *
 * <p>Writing the log can block on the console, so it runs on the boundedElastic scheduler.
 */
public class LogMailSenderAdapter implements MailSenderService {

    private static final Logger LOG = LoggerFactory.getLogger(LogMailSenderAdapter.class);

    private final Consumer<String> writer;

    /**
     * Writes the emails with the logger of this class, at level INFO.
     */
    public LogMailSenderAdapter() {
        this(LOG::info);
    }

    LogMailSenderAdapter(Consumer<String> writer) {
        this.writer = writer;
    }

    @Override
    public Mono<Void> send(MailMessageValue message) {
        return Mono.fromRunnable(() -> writer.accept(text(message))).subscribeOn(Schedulers.boundedElastic()).then();
    }

    private static String text(MailMessageValue message) {
        return "Email not sent (app.mail.mode=log)\nTo: " + message.to().value() + "\nSubject: " + message.subject()
                + "\n\n" + message.body();
    }
}
