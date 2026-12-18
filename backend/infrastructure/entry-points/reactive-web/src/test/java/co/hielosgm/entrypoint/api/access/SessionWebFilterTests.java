package co.hielosgm.entrypoint.api.access;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import co.hielosgm.entrypoint.api.shared.Requesters;
import co.hielosgm.model.access.entity.User;
import co.hielosgm.model.shared.enums.RoleScope;
import co.hielosgm.model.access.enums.UserStatus;
import co.hielosgm.model.access.exception.SessionInvalidException;
import co.hielosgm.model.access.value.EmailAddressValue;
import co.hielosgm.model.access.value.PersonNameValue;
import co.hielosgm.model.shared.value.RoleAssignmentValue;
import co.hielosgm.model.shared.value.RequesterValue;
import co.hielosgm.usecase.access.findcurrentsession.FindCurrentSessionQuery;
import co.hielosgm.usecase.access.findcurrentsession.FindCurrentSessionResult;
import co.hielosgm.usecase.access.findcurrentsession.FindCurrentSessionUseCase;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpCookie;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

/**
 * FR-ACC-003: every route of the API, except the public ones of the access module, needs a working
 * session in the cookie; the filter leaves the session in the request for the handlers (ADR-009). The
 * use case is a double.
 */
class SessionWebFilterTests {

    private static final String TOKEN = "q9Vx3mLr8TzK2pWb7NcY5hJd4FgS6aEu1oIyR0tUkXw";
    private static final UUID USER = UUID.fromString("00000000-0000-0000-0000-0000000000b1");
    private static final UUID ORGANIZATION = UUID.fromString("00000000-0000-0000-0000-0000000000c1");
    private static final FindCurrentSessionResult SESSION = session(List.of());

    private final FindCurrentSessionUseCase findCurrentSessionUseCase = mock(FindCurrentSessionUseCase.class);
    private final SessionWebFilter filter = new SessionWebFilter(findCurrentSessionUseCase);
    private final List<ServerWebExchange> passed = new ArrayList<>();
    private final WebFilterChain chain = exchange -> Mono.fromRunnable(() -> passed.add(exchange));

    @ParameterizedTest(name = "FR-ACC-003: {0} works without a session")
    @ValueSource(strings = {AccessRouterRest.SIGN_IN, AccessRouterRest.PASSWORD_RECOVERY,
        AccessRouterRest.PASSWORD_RESET, AccessRouterRest.SIGN_OUT})
    @DisplayName("FR-ACC-003: the public routes of the access module work without a session")
    void publicRoutesNeedNoSession(String path) {
        filter.filter(exchange(MockServerHttpRequest.post(path)), chain).block();

        assertThat(passed).hasSize(1);
        verifyNoInteractions(findCurrentSessionUseCase);
    }

    @ParameterizedTest(name = "FR-ACC-003: {0} is not a route of the API")
    @ValueSource(strings = {"/", "/auth/login", "/apidocs", "/api"})
    @DisplayName("FR-ACC-003: what is outside the API is not filtered")
    void outsideApiIsNotFiltered(String path) {
        filter.filter(exchange(MockServerHttpRequest.get(path)), chain).block();

        assertThat(passed).hasSize(1);
        verifyNoInteractions(findCurrentSessionUseCase);
    }

    @Test
    @DisplayName("FR-ACC-003: a working session lets the request pass and stays in it for the handler")
    void workingSessionPasses() {
        when(findCurrentSessionUseCase.execute(any())).thenReturn(Mono.just(SESSION));

        MockServerWebExchange exchange = exchange(MockServerHttpRequest.get(AccessRouterRest.CURRENT_SESSION)
                .cookie(new HttpCookie(AccessHandler.SESSION_COOKIE, TOKEN)));
        filter.filter(exchange, chain).block();

        assertThat(passed).singleElement()
                .satisfies(passedExchange -> assertThat(SessionWebFilter.currentSession(passedExchange))
                        .contains(SESSION));
        verify(findCurrentSessionUseCase).execute(new FindCurrentSessionQuery(TOKEN));
    }

    @Test
    @DisplayName("FR-ORG-003: the filter leaves the requester with the roles of the session, without judging them")
    void sessionLeavesRequesterWithItsRoles() {
        List<RoleAssignmentValue> roles = List.of(
                new RoleAssignmentValue("ADMINISTRATOR", RoleScope.ORGANIZATION, null),
                new RoleAssignmentValue("SELLER", RoleScope.SITE, UUID.fromString(
                        "00000000-0000-0000-0000-0000000000d1")));
        when(findCurrentSessionUseCase.execute(any())).thenReturn(Mono.just(session(roles)));

        filter.filter(exchange(MockServerHttpRequest.get("/api/v1/sites")), chain).block();

        assertThat(passed).singleElement()
                .satisfies(passedExchange -> assertThat(Requesters.current(passedExchange))
                        .contains(new RequesterValue(USER, ORGANIZATION, roles)));
    }

    @ParameterizedTest(name = "FR-ACC-003: {0} needs a session")
    @ValueSource(strings = {AccessRouterRest.CURRENT_SESSION, "/api/v1/sales", "/api/v2/anything"})
    @DisplayName("FR-ACC-003: any other route of the API without a working session is rejected before the handler")
    void otherRoutesNeedSession(String path) {
        when(findCurrentSessionUseCase.execute(any())).thenReturn(Mono.error(new SessionInvalidException()));

        assertThatThrownBy(() -> filter.filter(exchange(MockServerHttpRequest.get(path)), chain).block())
                .isInstanceOf(SessionInvalidException.class);

        assertThat(passed).isEmpty();
        verify(findCurrentSessionUseCase).execute(new FindCurrentSessionQuery(null));
    }

    @Test
    @DisplayName("FR-ACC-003: a request that did not pass the filter has no session")
    void requestWithoutFilterHasNoSession() {
        assertThat(SessionWebFilter.currentSession(exchange(MockServerHttpRequest.get("/api/v1/sales")))).isEmpty();
    }

    private static FindCurrentSessionResult session(List<RoleAssignmentValue> roles) {
        return new FindCurrentSessionResult(new User(USER, ORGANIZATION, new PersonNameValue("Ana Gómez"),
                new EmailAddressValue("ana@hielosgm.co"), "$argon2id$v=19$m=19456,t=2,p=1$c2FsdA$aGFzaA",
                UserStatus.ACTIVE, Instant.parse("2026-12-15T15:00:00Z")), roles,
                Instant.parse("2026-12-18T15:00:00Z"));
    }

    private static MockServerWebExchange exchange(MockServerHttpRequest.BaseBuilder<?> request) {
        return MockServerWebExchange.from(request);
    }
}
