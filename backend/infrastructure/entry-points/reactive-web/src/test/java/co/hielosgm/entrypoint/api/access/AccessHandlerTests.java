package co.hielosgm.entrypoint.api.access;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import co.hielosgm.entrypoint.api.access.request.PasswordResetRequest;
import co.hielosgm.entrypoint.api.access.request.SignInRequest;
import co.hielosgm.entrypoint.api.shared.ApiErrorHandler;
import co.hielosgm.model.access.entity.User;
import co.hielosgm.model.access.enums.UserStatus;
import co.hielosgm.model.access.exception.InvalidCredentialsException;
import co.hielosgm.model.access.exception.PasswordLinkExpiredException;
import co.hielosgm.model.access.exception.PasswordLinkInvalidException;
import co.hielosgm.model.access.exception.PasswordTooWeakException;
import co.hielosgm.model.access.exception.SessionInvalidException;
import co.hielosgm.model.access.value.EmailAddressValue;
import co.hielosgm.model.access.value.PersonNameValue;
import co.hielosgm.model.access.value.SessionTokenValue;
import co.hielosgm.model.organization.entity.Site;
import co.hielosgm.model.organization.enums.SiteStatus;
import co.hielosgm.model.organization.value.SiteNameValue;
import co.hielosgm.model.shared.enums.RoleScope;
import co.hielosgm.model.shared.value.RequesterValue;
import co.hielosgm.model.shared.value.RoleAssignmentValue;
import co.hielosgm.usecase.access.findcurrentsession.FindCurrentSessionQuery;
import co.hielosgm.usecase.access.findcurrentsession.FindCurrentSessionResult;
import co.hielosgm.usecase.access.findcurrentsession.FindCurrentSessionUseCase;
import co.hielosgm.usecase.access.requestpasswordrecovery.RequestPasswordRecoveryCommand;
import co.hielosgm.usecase.access.requestpasswordrecovery.RequestPasswordRecoveryUseCase;
import co.hielosgm.usecase.access.resetpassword.ResetPasswordCommand;
import co.hielosgm.usecase.access.resetpassword.ResetPasswordUseCase;
import co.hielosgm.usecase.access.signin.SignInCommand;
import co.hielosgm.usecase.access.signin.SignInResult;
import co.hielosgm.usecase.access.signin.SignInUseCase;
import co.hielosgm.usecase.access.signout.SignOutCommand;
import co.hielosgm.usecase.access.signout.SignOutUseCase;
import co.hielosgm.usecase.organization.listvisiblesites.ListVisibleSitesQuery;
import co.hielosgm.usecase.organization.listvisiblesites.ListVisibleSitesUseCase;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerCodecConfigurer;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.reactive.function.server.HandlerStrategies;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * FR-ACC-002: the routes to ask for a password link and to use it answer 202 and 204, and their errors
 * answer with Problem Details and the stable code of the broken rule. FR-ACC-001: signing in answers
 * 200 with the user, the roles and the session cookie, or 401. FR-ACC-003: the current session answers
 * 200 behind {@link SessionWebFilter}, or 401, and signing out answers 204 and clears the cookie. The use
 * cases are doubles.
 */
class AccessHandlerTests {

    private static final String TOKEN = "q9Vx3mLr8TzK2pWb7NcY5hJd4FgS6aEu1oIyR0tUkXw";
    private static final UUID USER = UUID.fromString("00000000-0000-0000-0000-0000000000b1");
    private static final Instant EXPIRES_AT = Instant.parse("2026-12-18T15:00:00Z");
    private static final UUID ORGANIZATION = UUID.fromString("00000000-0000-0000-0000-0000000000c1");
    private static final Site NORTH = new Site(UUID.fromString("00000000-0000-0000-0000-0000000000d1"),
            ORGANIZATION, new SiteNameValue("Sede norte"), SiteStatus.ACTIVE, 3);
    private static final Site SOUTH = new Site(UUID.fromString("00000000-0000-0000-0000-0000000000d2"),
            ORGANIZATION, new SiteNameValue("Sede sur"), SiteStatus.ACTIVE, 0);
    private static final User SIGNED_IN = new User(USER, ORGANIZATION,
            new PersonNameValue("Ana Gómez"), new EmailAddressValue("ana@hielosgm.co"),
            "$argon2id$v=19$m=19456,t=2,p=1$c2FsdA$aGFzaA", UserStatus.ACTIVE, Instant.parse("2026-12-15T15:00:00Z"));

    private final RequestPasswordRecoveryUseCase requestPasswordRecoveryUseCase =
            mock(RequestPasswordRecoveryUseCase.class);
    private final ResetPasswordUseCase resetPasswordUseCase = mock(ResetPasswordUseCase.class);
    private final SignInUseCase signInUseCase = mock(SignInUseCase.class);
    private final SignOutUseCase signOutUseCase = mock(SignOutUseCase.class);
    private final FindCurrentSessionUseCase findCurrentSessionUseCase = mock(FindCurrentSessionUseCase.class);
    private final ListVisibleSitesUseCase listVisibleSitesUseCase = mock(ListVisibleSitesUseCase.class);

    private final AccessHandler handler = new AccessHandler(requestPasswordRecoveryUseCase, resetPasswordUseCase,
            signInUseCase, signOutUseCase, listVisibleSitesUseCase);

    private final WebTestClient client = WebTestClient
            .bindToRouterFunction(new AccessRouterRest().accessRoutes(handler))
            .webFilter(new SessionWebFilter(findCurrentSessionUseCase))
            .handlerStrategies(HandlerStrategies.empty()
                    .codecs(codecs -> codecs.registerDefaults(true))
                    .exceptionHandler(new ApiErrorHandler(ServerCodecConfigurer.create())).build())
            .build();

    @Test
    @DisplayName("FR-ACC-002: asking for a link answers 202 without body and passes the normalized email")
    void recoveryAnswersAccepted() {
        when(requestPasswordRecoveryUseCase.execute(any())).thenReturn(Mono.empty());

        client.post().uri(AccessRouterRest.PASSWORD_RECOVERY).contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"email\":\" Ana@HielosGM.co \"}")
                .exchange()
                .expectStatus().isAccepted()
                .expectBody().isEmpty();

        ArgumentCaptor<RequestPasswordRecoveryCommand> command =
                ArgumentCaptor.forClass(RequestPasswordRecoveryCommand.class);
        verify(requestPasswordRecoveryUseCase).execute(command.capture());
        assertThat(command.getValue().email().value()).isEqualTo("ana@hielosgm.co");
    }

    @Test
    @DisplayName("FR-ACC-002: asking for a link without a valid email, or without body, answers INVALID_REQUEST")
    void recoveryWithoutValidEmailIsRejected() {
        for (String body : new String[] {"{\"email\":\"ana\"}", "{}", "{\"email\":null}"}) {
            client.post().uri(AccessRouterRest.PASSWORD_RECOVERY).contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(body)
                    .exchange()
                    .expectStatus().isBadRequest()
                    .expectBody().jsonPath("$.code").isEqualTo("INVALID_REQUEST");
        }
        client.post().uri(AccessRouterRest.PASSWORD_RECOVERY).contentType(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.code").isEqualTo("INVALID_REQUEST");

        verifyNoInteractions(requestPasswordRecoveryUseCase);
    }

    @Test
    @DisplayName("FR-ACC-002: using a valid link answers 204 without body and passes the token and the password")
    void resetAnswersNoContent() {
        when(resetPasswordUseCase.execute(any())).thenReturn(Mono.empty());

        client.post().uri(AccessRouterRest.PASSWORD_RESET).contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"token\":\"" + TOKEN + "\",\"password\":\" Hielo#2026 \"}")
                .exchange()
                .expectStatus().isNoContent()
                .expectBody().isEmpty();

        verify(resetPasswordUseCase).execute(new ResetPasswordCommand(TOKEN, " Hielo#2026 "));
    }

    @Test
    @DisplayName("FR-ACC-002: a used, unknown or expired link and a weak password answer 400 with their code")
    void resetErrorsAnswerTheirCode() {
        expectResetError(new PasswordLinkInvalidException(), "PASSWORD_LINK_INVALID");
        expectResetError(new PasswordLinkExpiredException(Instant.parse("2026-12-15T15:30:00Z")),
                "PASSWORD_LINK_EXPIRED");
        expectResetError(new PasswordTooWeakException("it has no digit"), "PASSWORD_TOO_WEAK");
    }

    @Test
    @DisplayName("FR-ACC-002: using a link without body answers INVALID_REQUEST")
    void resetWithoutBodyIsRejected() {
        client.post().uri(AccessRouterRest.PASSWORD_RESET).contentType(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.code").isEqualTo("INVALID_REQUEST");

        verifyNoInteractions(resetPasswordUseCase);
    }

    @Test
    @DisplayName("FR-ACC-002: the request to use a link never shows the token or the password in its text")
    void resetRequestIsMasked() {
        PasswordResetRequest request = new PasswordResetRequest(TOKEN, "Hielo#2026");

        assertThat(request.toString()).doesNotContain(TOKEN).doesNotContain("Hielo#2026");
    }

    @Test
    @DisplayName("FR-ACC-001: signing in answers 200 with the user, the roles, the expiry and the session cookie")
    void signInAnswersSessionCookie() {
        when(signInUseCase.execute(any())).thenReturn(Mono.just(new SignInResult(SIGNED_IN, List.of(
                new RoleAssignmentValue("ADMINISTRATOR", RoleScope.ORGANIZATION, null)),
                SessionTokenValue.of(TOKEN, "d".repeat(64)), EXPIRES_AT)));
        when(listVisibleSitesUseCase.execute(any())).thenReturn(Flux.just(NORTH, SOUTH));

        client.post().uri(AccessRouterRest.SIGN_IN).contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"email\":\" Ana@HielosGM.co \",\"password\":\" Hielo#2026 \"}")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().contentType(MediaType.APPLICATION_JSON)
                .expectCookie().valueEquals(AccessHandler.SESSION_COOKIE, TOKEN)
                .expectCookie().httpOnly(AccessHandler.SESSION_COOKIE, true)
                .expectCookie().secure(AccessHandler.SESSION_COOKIE, true)
                .expectCookie().sameSite(AccessHandler.SESSION_COOKIE, "Strict")
                .expectCookie().path(AccessHandler.SESSION_COOKIE, "/api")
                .expectCookie().maxAge(AccessHandler.SESSION_COOKIE, Duration.ofHours(24))
                .expectBody()
                .jsonPath("$.user").doesNotExist()
                .jsonPath("$.meta").doesNotExist()
                .jsonPath("$.data.user.id").isEqualTo(USER.toString())
                .jsonPath("$.data.user.name").isEqualTo("Ana Gómez")
                .jsonPath("$.data.user.email").isEqualTo("ana@hielosgm.co")
                .jsonPath("$.data.user.passwordHash").doesNotExist()
                .jsonPath("$.data.roles[0].name").isEqualTo("ADMINISTRATOR")
                .jsonPath("$.data.roles[0].scope").isEqualTo("ORGANIZATION")
                .jsonPath("$.data.roles[0].siteId").isEmpty()
                .jsonPath("$.data.sites[0].id").isEqualTo(NORTH.id().toString())
                .jsonPath("$.data.sites[0].name").isEqualTo("Sede norte")
                .jsonPath("$.data.sites[1].name").isEqualTo("Sede sur")
                .jsonPath("$.data.sites[0].version").doesNotExist()
                .jsonPath("$.data.expiresAt").isEqualTo("2026-12-18T10:00:00-05:00")
                .jsonPath("$.data.token").doesNotExist();

        verify(listVisibleSitesUseCase).execute(new ListVisibleSitesQuery(new RequesterValue(USER, ORGANIZATION,
                List.of(new RoleAssignmentValue("ADMINISTRATOR", RoleScope.ORGANIZATION, null)))));
        ArgumentCaptor<SignInCommand> command = ArgumentCaptor.forClass(SignInCommand.class);
        verify(signInUseCase).execute(command.capture());
        assertThat(command.getValue().email().value()).isEqualTo("ana@hielosgm.co");
        assertThat(command.getValue().password().value()).isEqualTo(" Hielo#2026 ");
    }

    @Test
    @DisplayName("FR-ACC-001: rejected credentials answer 401 INVALID_CREDENTIALS without a session cookie")
    void signInRejectedAnswersUnauthorized() {
        when(signInUseCase.execute(any())).thenReturn(Mono.error(new InvalidCredentialsException()));

        client.post().uri(AccessRouterRest.SIGN_IN).contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"email\":\"ana@hielosgm.co\",\"password\":\"Hielo#2027\"}")
                .exchange()
                .expectStatus().isUnauthorized()
                .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectCookie().doesNotExist(AccessHandler.SESSION_COOKIE)
                .expectBody()
                .jsonPath("$.code").isEqualTo("INVALID_CREDENTIALS")
                .jsonPath("$.instance").isEqualTo(AccessRouterRest.SIGN_IN);
    }

    @Test
    @DisplayName("FR-ACC-001: a sign-in without valid email, without password or without body is INVALID_REQUEST")
    void signInWithoutValidDataIsRejected() {
        for (String body : new String[] {"{\"email\":\"ana\",\"password\":\"Hielo#2026\"}",
            "{\"email\":\"ana@hielosgm.co\",\"password\":\"\"}", "{\"email\":\"ana@hielosgm.co\"}",
            "{\"password\":\"Hielo#2026\"}", "{}"}) {
            client.post().uri(AccessRouterRest.SIGN_IN).contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(body)
                    .exchange()
                    .expectStatus().isBadRequest()
                    .expectBody().jsonPath("$.code").isEqualTo("INVALID_REQUEST");
        }
        client.post().uri(AccessRouterRest.SIGN_IN).contentType(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.code").isEqualTo("INVALID_REQUEST");

        verifyNoInteractions(signInUseCase);
    }

    @Test
    @DisplayName("FR-ACC-001: the sign-in request never shows the password in its text")
    void signInRequestIsMasked() {
        SignInRequest request = new SignInRequest("ana@hielosgm.co", "Hielo#2026");

        assertThat(request.toString()).doesNotContain("Hielo#2026").contains("ana@hielosgm.co");
    }

    @Test
    @DisplayName("FR-ACC-003: the current session answers 200 with the user, the roles and the expiry, no token")
    void currentSessionAnswersData() {
        when(findCurrentSessionUseCase.execute(any())).thenReturn(Mono.just(new FindCurrentSessionResult(SIGNED_IN,
                List.of(new RoleAssignmentValue("ADMINISTRATOR", RoleScope.ORGANIZATION, null)), EXPIRES_AT)));
        when(listVisibleSitesUseCase.execute(any())).thenReturn(Flux.just(NORTH));

        client.get().uri(AccessRouterRest.CURRENT_SESSION)
                .cookie(AccessHandler.SESSION_COOKIE, TOKEN)
                .exchange()
                .expectStatus().isOk()
                .expectHeader().contentType(MediaType.APPLICATION_JSON)
                .expectCookie().doesNotExist(AccessHandler.SESSION_COOKIE)
                .expectBody()
                .jsonPath("$.meta").doesNotExist()
                .jsonPath("$.data.user.id").isEqualTo(USER.toString())
                .jsonPath("$.data.user.name").isEqualTo("Ana Gómez")
                .jsonPath("$.data.user.email").isEqualTo("ana@hielosgm.co")
                .jsonPath("$.data.user.passwordHash").doesNotExist()
                .jsonPath("$.data.roles[0].name").isEqualTo("ADMINISTRATOR")
                .jsonPath("$.data.roles[0].scope").isEqualTo("ORGANIZATION")
                .jsonPath("$.data.roles[0].siteId").isEmpty()
                .jsonPath("$.data.sites.length()").isEqualTo(1)
                .jsonPath("$.data.sites[0].name").isEqualTo("Sede norte")
                .jsonPath("$.data.expiresAt").isEqualTo("2026-12-18T10:00:00-05:00")
                .jsonPath("$.data.token").doesNotExist();

        verify(findCurrentSessionUseCase).execute(new FindCurrentSessionQuery(TOKEN));
        verify(listVisibleSitesUseCase).execute(new ListVisibleSitesQuery(new RequesterValue(USER, ORGANIZATION,
                List.of(new RoleAssignmentValue("ADMINISTRATOR", RoleScope.ORGANIZATION, null)))));
    }

    @Test
    @DisplayName("FR-ACC-003: without a working session the current session answers 401 SESSION_INVALID")
    void currentSessionWithoutSessionIsRejected() {
        when(findCurrentSessionUseCase.execute(any())).thenReturn(Mono.error(new SessionInvalidException()));

        client.get().uri(AccessRouterRest.CURRENT_SESSION)
                .exchange()
                .expectStatus().isUnauthorized()
                .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .jsonPath("$.code").isEqualTo("SESSION_INVALID")
                .jsonPath("$.instance").isEqualTo(AccessRouterRest.CURRENT_SESSION);

        verify(findCurrentSessionUseCase).execute(new FindCurrentSessionQuery(null));
    }

    @Test
    @DisplayName("FR-ACC-003: the current session, served without the session filter, answers 401 SESSION_INVALID")
    void currentSessionNeedsTheFilter() {
        WebTestClient withoutFilter = WebTestClient
                .bindToRouterFunction(new AccessRouterRest().accessRoutes(handler))
                .handlerStrategies(HandlerStrategies.empty()
                        .codecs(codecs -> codecs.registerDefaults(true))
                        .exceptionHandler(new ApiErrorHandler(ServerCodecConfigurer.create())).build())
                .build();

        withoutFilter.get().uri(AccessRouterRest.CURRENT_SESSION)
                .cookie(AccessHandler.SESSION_COOKIE, TOKEN)
                .exchange()
                .expectStatus().isUnauthorized()
                .expectBody().jsonPath("$.code").isEqualTo("SESSION_INVALID");
    }

    @Test
    @DisplayName("FR-ACC-003: signing out answers 204, closes the session of the cookie and clears the cookie")
    void signOutClearsCookie() {
        when(signOutUseCase.execute(any())).thenReturn(Mono.empty());

        client.post().uri(AccessRouterRest.SIGN_OUT)
                .cookie(AccessHandler.SESSION_COOKIE, TOKEN)
                .exchange()
                .expectStatus().isNoContent()
                .expectCookie().valueEquals(AccessHandler.SESSION_COOKIE, "")
                .expectCookie().maxAge(AccessHandler.SESSION_COOKIE, Duration.ZERO)
                .expectCookie().httpOnly(AccessHandler.SESSION_COOKIE, true)
                .expectCookie().secure(AccessHandler.SESSION_COOKIE, true)
                .expectCookie().sameSite(AccessHandler.SESSION_COOKIE, "Strict")
                .expectCookie().path(AccessHandler.SESSION_COOKIE, "/api")
                .expectBody().isEmpty();

        verify(signOutUseCase).execute(new SignOutCommand(TOKEN));
        verifyNoInteractions(findCurrentSessionUseCase);
    }

    @Test
    @DisplayName("FR-ACC-003: signing out without a cookie also answers 204 and clears the cookie")
    void signOutWithoutCookieAnswersNoContent() {
        when(signOutUseCase.execute(any())).thenReturn(Mono.empty());

        client.post().uri(AccessRouterRest.SIGN_OUT)
                .exchange()
                .expectStatus().isNoContent()
                .expectCookie().maxAge(AccessHandler.SESSION_COOKIE, Duration.ZERO);

        verify(signOutUseCase).execute(new SignOutCommand(null));
    }

    private void expectResetError(RuntimeException error, String code) {
        when(resetPasswordUseCase.execute(any())).thenReturn(Mono.error(error));

        client.post().uri(AccessRouterRest.PASSWORD_RESET).contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"token\":\"" + TOKEN + "\",\"password\":\"Hielo#2026\"}")
                .exchange()
                .expectStatus().isBadRequest()
                .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .jsonPath("$.code").isEqualTo(code)
                .jsonPath("$.instance").isEqualTo(AccessRouterRest.PASSWORD_RESET);
    }
}
