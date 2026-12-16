package co.hielosgm.entrypoint.api.access;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import co.hielosgm.entrypoint.api.shared.ApiErrorHandler;
import co.hielosgm.model.access.exception.PasswordLinkExpiredException;
import co.hielosgm.model.access.exception.PasswordLinkInvalidException;
import co.hielosgm.model.access.exception.PasswordTooWeakException;
import co.hielosgm.usecase.access.RequestPasswordRecoveryCommand;
import co.hielosgm.usecase.access.RequestPasswordRecoveryUseCase;
import co.hielosgm.usecase.access.ResetPasswordCommand;
import co.hielosgm.usecase.access.ResetPasswordUseCase;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerCodecConfigurer;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.reactive.function.server.HandlerStrategies;
import reactor.core.publisher.Mono;

/**
 * FR-ACC-002: the routes to ask for a password link and to use it answer 202 and 204, and their errors
 * answer with Problem Details and the stable code of the broken rule. The use cases are doubles.
 */
class AccessHandlerTests {

    private static final String TOKEN = "q9Vx3mLr8TzK2pWb7NcY5hJd4FgS6aEu1oIyR0tUkXw";

    private final RequestPasswordRecoveryUseCase requestPasswordRecoveryUseCase =
            mock(RequestPasswordRecoveryUseCase.class);
    private final ResetPasswordUseCase resetPasswordUseCase = mock(ResetPasswordUseCase.class);

    private final WebTestClient client = WebTestClient
            .bindToRouterFunction(
                    new AccessRouterRest().accessRoutes(
                            new AccessHandler(requestPasswordRecoveryUseCase, resetPasswordUseCase)))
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
