package co.hielosgm.entrypoint.api.access;

import co.hielosgm.model.access.value.EmailAddressValue;
import co.hielosgm.usecase.access.RequestPasswordRecoveryCommand;
import co.hielosgm.usecase.access.RequestPasswordRecoveryUseCase;
import co.hielosgm.usecase.access.ResetPasswordCommand;
import co.hielosgm.usecase.access.ResetPasswordUseCase;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import org.springframework.web.server.ServerWebInputException;
import reactor.core.publisher.Mono;

/**
 * FR-ACC-002: serves the routes of {@link AccessRouterRest}: it reads the body, calls the use case and
 * answers. The errors are answered by {@code ApiErrorHandler}.
 */
@Component
public class AccessHandler {

    private final RequestPasswordRecoveryUseCase requestPasswordRecoveryUseCase;
    private final ResetPasswordUseCase resetPasswordUseCase;

    public AccessHandler(RequestPasswordRecoveryUseCase requestPasswordRecoveryUseCase,
            ResetPasswordUseCase resetPasswordUseCase) {
        this.requestPasswordRecoveryUseCase = requestPasswordRecoveryUseCase;
        this.resetPasswordUseCase = resetPasswordUseCase;
    }

    /**
     * Asks for a new password link and answers 202, whether the email has an account or not. A body
     * without a valid email is a malformed request.
     */
    public Mono<ServerResponse> requestPasswordRecovery(ServerRequest request) {
        return request.bodyToMono(PasswordRecoveryRequest.class)
                .switchIfEmpty(Mono.error(() -> new ServerWebInputException("The body is required")))
                .map(body -> new RequestPasswordRecoveryCommand(new EmailAddressValue(body.email())))
                .onErrorMap(IllegalArgumentException.class, error -> new ServerWebInputException(error.getMessage()))
                .flatMap(requestPasswordRecoveryUseCase::execute)
                .then(ServerResponse.accepted().build());
    }

    /**
     * Creates or resets the password with the token of a link and answers 204.
     */
    public Mono<ServerResponse> resetPassword(ServerRequest request) {
        return request.bodyToMono(PasswordResetRequest.class)
                .switchIfEmpty(Mono.error(() -> new ServerWebInputException("The body is required")))
                .map(body -> new ResetPasswordCommand(body.token(), body.password()))
                .flatMap(resetPasswordUseCase::execute)
                .then(ServerResponse.noContent().build());
    }
}
