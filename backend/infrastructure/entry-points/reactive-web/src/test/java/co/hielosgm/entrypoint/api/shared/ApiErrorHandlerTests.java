package co.hielosgm.entrypoint.api.shared;

import static org.assertj.core.api.Assertions.assertThat;

import co.hielosgm.model.access.exception.InvalidCredentialsException;
import co.hielosgm.model.access.exception.PasswordLinkExpiredException;
import co.hielosgm.model.access.exception.PasswordLinkInvalidException;
import co.hielosgm.model.access.exception.PasswordTooWeakException;
import co.hielosgm.model.access.exception.SessionInvalidException;
import co.hielosgm.model.idempotency.exception.IdempotencyKeyReusedException;
import co.hielosgm.model.idempotency.value.IdempotencyKeyValue;
import co.hielosgm.model.shared.enums.ErrorCode;
import co.hielosgm.model.shared.exception.AccessDeniedException;
import co.hielosgm.model.shared.exception.BusinessRuleException;
import com.jayway.jsonpath.JsonPath;
import java.time.Instant;
import java.util.Arrays;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerCodecConfigurer;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebInputException;
import reactor.core.publisher.Mono;

/**
 * NFR-UX-001: every error of the API answers with Problem Details, a stable code that the interface
 * translates and a text in Spanish, and never shows the internal message of the exception.
 */
class ApiErrorHandlerTests {

    private static final String PATH = "/api/v1/sales";
    private static final String INTERNAL_DETAIL = "internal-detail-that-must-not-leak";

    private final ApiErrorHandler handler = new ApiErrorHandler(ServerCodecConfigurer.create());

    static Stream<Arguments> errors() {
        IdempotencyKeyValue key = new IdempotencyKeyValue(UUID.fromString("7f3c2a9e-1b4d-4c8e-9a6f-2d5e8b1c0a73"));
        return Stream.of(
                Arguments.of(new ServerWebInputException(INTERNAL_DETAIL), 400, "INVALID_REQUEST"),
                Arguments.of(new ResponseStatusException(HttpStatus.NOT_FOUND, INTERNAL_DETAIL), 404,
                        "RESOURCE_NOT_FOUND"),
                Arguments.of(new ResponseStatusException(HttpStatus.METHOD_NOT_ALLOWED, INTERNAL_DETAIL), 405,
                        "INVALID_REQUEST"),
                Arguments.of(new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, INTERNAL_DETAIL), 415,
                        "INVALID_REQUEST"),
                Arguments.of(new IdempotencyKeyReusedException(key), 409, "IDEMPOTENCY_KEY_REUSED"),
                Arguments.of(new OptimisticLockingFailureException(INTERNAL_DETAIL), 409, "CONCURRENT_MODIFICATION"),
                Arguments.of(new PasswordLinkInvalidException(), 400, "PASSWORD_LINK_INVALID"),
                Arguments.of(new PasswordLinkExpiredException(Instant.parse("2026-12-15T15:30:00Z")), 400,
                        "PASSWORD_LINK_EXPIRED"),
                Arguments.of(new PasswordTooWeakException(INTERNAL_DETAIL), 400, "PASSWORD_TOO_WEAK"),
                Arguments.of(new InvalidCredentialsException(), 401, "INVALID_CREDENTIALS"),
                Arguments.of(new SessionInvalidException(), 401, "SESSION_INVALID"),
                Arguments.of(new AccessDeniedException(), 403, "ACCESS_DENIED"),
                Arguments.of(new IllegalArgumentException(INTERNAL_DETAIL), 500, "INTERNAL_ERROR"),
                Arguments.of(new IllegalStateException(INTERNAL_DETAIL), 500, "INTERNAL_ERROR"),
                Arguments.of(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, INTERNAL_DETAIL), 500,
                        "INTERNAL_ERROR"));
    }

    @ParameterizedTest(name = "NFR-UX-001: {0} answers {1} with the code {2}")
    @MethodSource("errors")
    void translatesError(Throwable error, int status, String code) {
        MockServerWebExchange exchange = handle(error);

        assertThat(exchange.getResponse().getStatusCode().value()).isEqualTo(status);
        assertThat(exchange.getResponse().getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
        String body = body(exchange);
        assertThat((String) JsonPath.read(body, "$.code")).isEqualTo(code);
        assertThat((Integer) JsonPath.read(body, "$.status")).isEqualTo(status);
        assertThat((String) JsonPath.read(body, "$.instance")).isEqualTo(PATH);
    }

    @ParameterizedTest(name = "NFR-UX-001: {0} never shows the internal message of the exception")
    @MethodSource("errors")
    void hidesInternalMessage(Throwable error, int status, String code) {
        String body = body(handle(error));

        assertThat(body).doesNotContain(INTERNAL_DETAIL).doesNotContain("7f3c2a9e").doesNotContain("Exception");
    }

    @ParameterizedTest(name = "NFR-UX-001: the code {0} answers {1} with the title \"{2}\"")
    @CsvSource(delimiter = '|', value = {
        "INVALID_REQUEST         | 400 | Solicitud inválida",
        "RESOURCE_NOT_FOUND      | 404 | Recurso no encontrado",
        "IDEMPOTENCY_KEY_REUSED  | 409 | Solicitud repetida con otros datos",
        "CONCURRENT_MODIFICATION | 409 | Registro modificado por otra persona",
        "PASSWORD_LINK_INVALID   | 400 | Enlace no válido",
        "PASSWORD_LINK_EXPIRED   | 400 | Enlace vencido",
        "PASSWORD_TOO_WEAK       | 400 | Contraseña insegura",
        "INVALID_CREDENTIALS     | 401 | Correo o contraseña incorrectos",
        "SESSION_INVALID         | 401 | Sesión no válida",
        "ACCESS_DENIED           | 403 | Sin permiso",
        "SITE_NAME_INVALID       | 400 | Nombre de sede no válido",
        "SITE_NAME_TAKEN         | 409 | Nombre de sede repetido",
        "STORAGE_UNIT_INVALID    | 400 | Unidad no válida",
        "MEASUREMENT_UNIT_NAME_INVALID   | 400 | Nombre de unidad no válido",
        "MEASUREMENT_UNIT_SYMBOL_INVALID | 400 | Símbolo no válido",
        "MEASUREMENT_UNIT_NAME_TAKEN     | 409 | Nombre de unidad repetido",
        "MEASUREMENT_UNIT_SYMBOL_TAKEN   | 409 | Símbolo repetido",
        "MEASUREMENT_UNIT_IN_USE         | 409 | Unidad en uso",
        "INTERNAL_ERROR          | 500 | Error inesperado"
    })
    void translatesEveryCodeToSpanish(ErrorCode code, int status, String title) {
        String body = body(handle(new SampleRuleException(code)));

        assertThat((Integer) JsonPath.read(body, "$.status")).isEqualTo(status);
        assertThat((String) JsonPath.read(body, "$.title")).isEqualTo(title);
        assertThat((String) JsonPath.read(body, "$.detail")).isNotBlank().endsWith(".");
        assertThat((String) JsonPath.read(body, "$.code")).isEqualTo(code.name());
    }

    @Test
    @DisplayName("NFR-UX-001: every error code has its own status and Spanish texts")
    void everyCodeHasSpanishTexts() {
        assertThat(Arrays.stream(ErrorCode.values()).map(code -> body(handle(new SampleRuleException(code)))))
                .allSatisfy(body -> {
                    assertThat((String) JsonPath.read(body, "$.title")).isNotBlank();
                    assertThat((String) JsonPath.read(body, "$.detail")).isNotBlank();
                })
                .extracting(body -> (String) JsonPath.read(body, "$.detail"))
                .doesNotHaveDuplicates();
    }

    @Test
    @DisplayName("NFR-UX-001: an error after the response was sent is passed on unchanged")
    void passesErrorWhenResponseIsCommitted() {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get(PATH));
        exchange.getResponse().setComplete().block();
        IllegalStateException error = new IllegalStateException(INTERNAL_DETAIL);

        Throwable passed = handler.handle(exchange, error).then(Mono.<Throwable>empty())
                .onErrorResume(Mono::just).block();

        assertThat(passed).isSameAs(error);
    }

    private MockServerWebExchange handle(Throwable error) {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.post(PATH));
        handler.handle(exchange, error).block();
        return exchange;
    }

    private static String body(MockServerWebExchange exchange) {
        return exchange.getResponse().getBodyAsString().block();
    }

    private static final class SampleRuleException extends BusinessRuleException {

        private static final long serialVersionUID = 1L;

        SampleRuleException(ErrorCode code) {
            super(code, INTERNAL_DETAIL);
        }
    }
}
