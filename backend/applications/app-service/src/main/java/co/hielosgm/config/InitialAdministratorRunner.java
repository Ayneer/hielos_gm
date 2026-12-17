package co.hielosgm.config;

import co.hielosgm.usecase.access.provisioninitialadministrator.ProvisionInitialAdministratorCommand;
import co.hielosgm.usecase.access.provisioninitialadministrator.ProvisionInitialAdministratorResult;
import co.hielosgm.usecase.access.provisioninitialadministrator.ProvisionInitialAdministratorUseCase;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * FR-ACC-009: gives a new installation its administrator when the application starts (ADR-006).
 *
 * <p>It runs once, before the server takes requests, and waits for the provisioning: it is the only
 * place of the backend allowed to block a flow ({@code TransactionRules}). An installation that
 * already has an administrator does not need the variables. A new installation without valid data
 * does not start.
 */
@Component
public class InitialAdministratorRunner implements ApplicationRunner {

    /** Longest wait for the provisioning before the start fails. */
    static final Duration TIMEOUT = Duration.ofMinutes(1);

    private static final Logger LOG = LoggerFactory.getLogger(InitialAdministratorRunner.class);

    private final ProvisionInitialAdministratorUseCase provisionInitialAdministratorUseCase;
    private final ProvisionInitialAdministratorCommand command;

    public InitialAdministratorRunner(ProvisionInitialAdministratorUseCase provisionInitialAdministratorUseCase,
            @Value("${app.initial-administrator.name:}") String name,
            @Value("${app.initial-administrator.email:}") String email,
            @Value("${app.public-url:}") String publicUrl) {
        this.provisionInitialAdministratorUseCase = provisionInitialAdministratorUseCase;
        this.command = new ProvisionInitialAdministratorCommand(name, email, publicUrl);
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            provisionInitialAdministratorUseCase.execute(command)
                    .filter(ProvisionInitialAdministratorResult::provisioned)
                    .blockOptional(TIMEOUT)
                    .ifPresent(result -> LOG.info("Initial administrator {} provisioned; the link to create the"
                            + " password was sent by email", result.userId()));
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException("Cannot provision the initial administrator of this new installation: "
                    + exception.getMessage() + ". Set INITIAL_ADMIN_NAME, INITIAL_ADMIN_EMAIL and APP_PUBLIC_URL.",
                    exception);
        }
    }
}
