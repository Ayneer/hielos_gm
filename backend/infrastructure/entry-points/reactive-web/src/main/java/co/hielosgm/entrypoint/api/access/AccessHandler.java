package co.hielosgm.entrypoint.api.access;

import co.hielosgm.entrypoint.api.access.request.PasswordRecoveryRequest;
import co.hielosgm.entrypoint.api.access.request.PasswordResetRequest;
import co.hielosgm.entrypoint.api.access.request.SignInRequest;
import co.hielosgm.entrypoint.api.access.response.SignInResponse;
import co.hielosgm.entrypoint.api.shared.ApiResponse;
import co.hielosgm.model.access.entity.Session;
import co.hielosgm.model.access.value.EmailAddressValue;
import co.hielosgm.model.access.value.RawPasswordValue;
import co.hielosgm.model.access.value.SessionTokenValue;
import co.hielosgm.usecase.access.requestpasswordrecovery.RequestPasswordRecoveryCommand;
import co.hielosgm.usecase.access.requestpasswordrecovery.RequestPasswordRecoveryUseCase;
import co.hielosgm.usecase.access.resetpassword.ResetPasswordCommand;
import co.hielosgm.usecase.access.resetpassword.ResetPasswordUseCase;
import co.hielosgm.usecase.access.signin.SignInCommand;
import co.hielosgm.usecase.access.signin.SignInUseCase;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import org.springframework.web.server.ServerWebInputException;
import reactor.core.publisher.Mono;

/**
 * FR-ACC-002: serves the routes of {@link AccessRouterRest}: it reads the body, calls the use case and
 * answers. The errors are answered by {@code ApiErrorHandler}. FR-ACC-001: the sign-in puts the token
 * of the session only in an HttpOnly cookie (ADR-009).
 */
@Component
public class AccessHandler {

    /** Name of the cookie that carries the token of the session (ADR-009). */
    public static final String SESSION_COOKIE = "HGM_SESSION";

    /** The cookie only goes back to the API, never to the pages of the frontend. */
    private static final String SESSION_COOKIE_PATH = "/api";

    private final RequestPasswordRecoveryUseCase requestPasswordRecoveryUseCase;
    private final ResetPasswordUseCase resetPasswordUseCase;
    private final SignInUseCase signInUseCase;

    public AccessHandler(RequestPasswordRecoveryUseCase requestPasswordRecoveryUseCase,
            ResetPasswordUseCase resetPasswordUseCase, SignInUseCase signInUseCase) {
        this.requestPasswordRecoveryUseCase = requestPasswordRecoveryUseCase;
        this.resetPasswordUseCase = resetPasswordUseCase;
        this.signInUseCase = signInUseCase;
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

    /**
     * FR-ACC-001: signs in and answers 200 with the user, the roles and the expiry in {@code data}
     * (ADR-010), and the token of the session in the cookie {@value #SESSION_COOKIE}. A body without a
     * valid email or without a password is a malformed request.
     */
    public Mono<ServerResponse> signIn(ServerRequest request) {
        return request.bodyToMono(SignInRequest.class)
                .switchIfEmpty(Mono.error(() -> new ServerWebInputException("The body is required")))
                .map(body -> new SignInCommand(new EmailAddressValue(body.email()),
                        RawPasswordValue.of(body.password())))
                .onErrorMap(IllegalArgumentException.class, error -> new ServerWebInputException(error.getMessage()))
                .flatMap(signInUseCase::execute)
                .flatMap(result -> ServerResponse.ok()
                        .cookie(sessionCookie(result.token()))
                        .bodyValue(ApiResponse.of(SignInResponse.from(result))));
    }

    /**
     * The cookie of the session: unreadable by JavaScript, only over HTTPS, never sent by another site
     * and only to the API, for as long as the session lasts.
     */
    private static ResponseCookie sessionCookie(SessionTokenValue token) {
        return ResponseCookie.from(SESSION_COOKIE, token.value())
                .httpOnly(true)
                .secure(true)
                .sameSite("Strict")
                .path(SESSION_COOKIE_PATH)
                .maxAge(Session.VALIDITY)
                .build();
    }
}
