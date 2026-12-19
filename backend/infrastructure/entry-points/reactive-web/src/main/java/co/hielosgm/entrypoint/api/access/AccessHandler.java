package co.hielosgm.entrypoint.api.access;

import co.hielosgm.entrypoint.api.access.request.PasswordRecoveryRequest;
import co.hielosgm.entrypoint.api.access.request.PasswordResetRequest;
import co.hielosgm.entrypoint.api.access.request.SignInRequest;
import co.hielosgm.entrypoint.api.access.response.CurrentSessionResponse;
import co.hielosgm.entrypoint.api.access.response.SignInResponse;
import co.hielosgm.entrypoint.api.shared.ApiResponse;
import co.hielosgm.model.access.entity.Session;
import co.hielosgm.model.access.exception.SessionInvalidException;
import co.hielosgm.model.access.value.EmailAddressValue;
import co.hielosgm.model.access.value.RawPasswordValue;
import co.hielosgm.model.access.value.SessionTokenValue;
import co.hielosgm.model.organization.entity.Site;
import co.hielosgm.model.shared.value.RequesterValue;
import co.hielosgm.usecase.access.requestpasswordrecovery.RequestPasswordRecoveryCommand;
import co.hielosgm.usecase.access.requestpasswordrecovery.RequestPasswordRecoveryUseCase;
import co.hielosgm.usecase.access.resetpassword.ResetPasswordCommand;
import co.hielosgm.usecase.access.resetpassword.ResetPasswordUseCase;
import co.hielosgm.usecase.access.signin.SignInCommand;
import co.hielosgm.usecase.access.signin.SignInUseCase;
import co.hielosgm.usecase.access.signout.SignOutCommand;
import co.hielosgm.usecase.access.signout.SignOutUseCase;
import co.hielosgm.usecase.organization.listvisiblesites.ListVisibleSitesQuery;
import co.hielosgm.usecase.organization.listvisiblesites.ListVisibleSitesUseCase;
import java.time.Duration;
import java.util.List;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import org.springframework.web.server.ServerWebInputException;
import reactor.core.publisher.Mono;

/**
 * FR-ACC-002: serves the routes of {@link AccessRouterRest}: it reads the body, calls the use case and
 * answers. The errors are answered by {@code ApiErrorHandler}. FR-ACC-001: the sign-in puts the token
 * of the session only in an HttpOnly cookie (ADR-009). FR-ACC-003: the current session comes from
 * {@link SessionWebFilter}, and the sign-out closes the session and clears the cookie.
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
    private final SignOutUseCase signOutUseCase;
    private final ListVisibleSitesUseCase listVisibleSitesUseCase;

    public AccessHandler(RequestPasswordRecoveryUseCase requestPasswordRecoveryUseCase,
            ResetPasswordUseCase resetPasswordUseCase, SignInUseCase signInUseCase, SignOutUseCase signOutUseCase,
            ListVisibleSitesUseCase listVisibleSitesUseCase) {
        this.requestPasswordRecoveryUseCase = requestPasswordRecoveryUseCase;
        this.resetPasswordUseCase = resetPasswordUseCase;
        this.signInUseCase = signInUseCase;
        this.signOutUseCase = signOutUseCase;
        this.listVisibleSitesUseCase = listVisibleSitesUseCase;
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
     * valid email or without a password is a malformed request. FR-ORG-002: the body also carries the
     * sites that the user sees, to choose the active site (ADR-011).
     */
    public Mono<ServerResponse> signIn(ServerRequest request) {
        return request.bodyToMono(SignInRequest.class)
                .switchIfEmpty(Mono.error(() -> new ServerWebInputException("The body is required")))
                .map(body -> new SignInCommand(new EmailAddressValue(body.email()),
                        RawPasswordValue.of(body.password())))
                .onErrorMap(IllegalArgumentException.class, error -> new ServerWebInputException(error.getMessage()))
                .flatMap(signInUseCase::execute)
                .flatMap(result -> visibleSites(new RequesterValue(result.user().id(),
                        result.user().organizationId(), result.roles()))
                        .flatMap(sites -> ServerResponse.ok()
                                .cookie(sessionCookie(result.token()))
                                .bodyValue(ApiResponse.of(SignInResponse.from(result, sites)))));
    }

    /**
     * FR-ACC-003: closes the session of the cookie, if it is open, and answers 204 with the cookie
     * cleared. Without a cookie, or with a session already closed or expired, it answers the same.
     */
    public Mono<ServerResponse> signOut(ServerRequest request) {
        return signOutUseCase.execute(new SignOutCommand(SessionWebFilter.sessionToken(request.exchange())))
                .then(ServerResponse.noContent().cookie(sessionCookie("", Duration.ZERO)).build());
    }

    /**
     * FR-ACC-003: answers 200 with the user, the roles and the expiry of the session of the request in
     * {@code data} (ADR-010), as {@link SessionWebFilter} found it. Without it, the request has no
     * session. FR-ORG-002: it also answers the sites that the user sees now, so a new site appears
     * after reloading the page.
     */
    public Mono<ServerResponse> findCurrentSession(ServerRequest request) {
        return Mono.justOrEmpty(SessionWebFilter.currentSession(request.exchange()))
                .switchIfEmpty(Mono.error(SessionInvalidException::new))
                .flatMap(session -> visibleSites(SessionWebFilter.requesterOf(session))
                        .flatMap(sites -> ServerResponse.ok()
                                .bodyValue(ApiResponse.of(CurrentSessionResponse.from(session, sites)))));
    }

    /**
     * FR-ORG-002: the sites that the user may choose as active site, ordered by name.
     */
    private Mono<List<Site>> visibleSites(RequesterValue requester) {
        return listVisibleSitesUseCase.execute(new ListVisibleSitesQuery(requester)).collectList();
    }

    /**
     * The cookie of the session: unreadable by JavaScript, only over HTTPS, never sent by another site
     * and only to the API, for as long as the session lasts.
     */
    private static ResponseCookie sessionCookie(SessionTokenValue token) {
        return sessionCookie(token.value(), Session.VALIDITY);
    }

    /**
     * The cookie of the session with the given value and life; an empty value with no life clears it in
     * the browser.
     */
    private static ResponseCookie sessionCookie(String value, Duration maxAge) {
        return ResponseCookie.from(SESSION_COOKIE, value)
                .httpOnly(true)
                .secure(true)
                .sameSite("Strict")
                .path(SESSION_COOKIE_PATH)
                .maxAge(maxAge)
                .build();
    }
}
