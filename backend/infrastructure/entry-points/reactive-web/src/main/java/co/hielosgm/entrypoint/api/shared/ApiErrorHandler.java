package co.hielosgm.entrypoint.api.shared;

import co.hielosgm.model.shared.exception.BusinessRuleException;
import co.hielosgm.model.shared.enums.ErrorCode;
import java.net.URI;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ResolvableType;
import org.springframework.core.annotation.Order;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.codec.HttpMessageWriter;
import org.springframework.http.codec.ServerCodecConfigurer;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebExceptionHandler;
import reactor.core.publisher.Mono;

/**
 * NFR-UX-001: answers every error of the API with Problem Details (RFC 9457) and a stable code that
 * the interface translates (ADR-005).
 *
 * <p>The body is {@code application/problem+json} with {@code type}, {@code title}, {@code status},
 * {@code detail}, {@code instance} and the extension {@code code}. The title and the detail are the
 * Spanish texts of the code, never the message of the exception, which only goes to the log. A
 * {@link BusinessRuleException} brings its own code; a malformed request is
 * {@link ErrorCode#INVALID_REQUEST} (with the 4xx status that WebFlux chose), an unknown route
 * {@link ErrorCode#RESOURCE_NOT_FOUND}, a version conflict {@link ErrorCode#CONCURRENT_MODIFICATION},
 * and anything else {@link ErrorCode#INTERNAL_ERROR}. It runs before the error handler of Spring Boot,
 * whose order is -1.
 */
@Component
@Order(-2)
public class ApiErrorHandler implements WebExceptionHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(ApiErrorHandler.class);

    /** Name of the extension of Problem Details that carries the stable code. */
    public static final String CODE = "code";

    private static final Map<ErrorCode, ErrorText> TEXTS = texts();
    private static final ResolvableType PROBLEM_TYPE = ResolvableType.forClass(ProblemDetail.class);

    private final List<HttpMessageWriter<?>> writers;

    /**
     * Creates the handler with the codecs of the application, which write the JSON body.
     */
    public ApiErrorHandler(ServerCodecConfigurer codecs) {
        this.writers = codecs.getWriters();
    }

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable error) {
        if (exchange.getResponse().isCommitted()) {
            return Mono.error(error);
        }
        ErrorCode code = codeOf(error);
        ErrorText text = TEXTS.get(code);
        HttpStatusCode status = statusOf(code, error, text);
        log(exchange, code, error);

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, text.detail());
        problem.setTitle(text.title());
        problem.setInstance(URI.create(exchange.getRequest().getPath().value()));
        problem.setProperty(CODE, code.name());
        exchange.getResponse().setStatusCode(status);
        return jsonWriter().write(Mono.just(problem), PROBLEM_TYPE, MediaType.APPLICATION_PROBLEM_JSON,
                exchange.getResponse(), Map.of());
    }

    /**
     * The codec of the application that writes Problem Details as JSON.
     */
    @SuppressWarnings("unchecked")
    private HttpMessageWriter<ProblemDetail> jsonWriter() {
        return (HttpMessageWriter<ProblemDetail>) writers.stream()
                .filter(writer -> writer.canWrite(PROBLEM_TYPE, MediaType.APPLICATION_PROBLEM_JSON))
                .findFirst()
                .orElseThrow();
    }

    private static ErrorCode codeOf(Throwable error) {
        if (error instanceof BusinessRuleException rule) {
            return rule.code();
        }
        if (error instanceof OptimisticLockingFailureException) {
            return ErrorCode.CONCURRENT_MODIFICATION;
        }
        if (error instanceof ResponseStatusException response && response.getStatusCode().is4xxClientError()) {
            return response.getStatusCode().value() == HttpStatus.NOT_FOUND.value()
                    ? ErrorCode.RESOURCE_NOT_FOUND
                    : ErrorCode.INVALID_REQUEST;
        }
        return ErrorCode.INTERNAL_ERROR;
    }

    /**
     * The status of the code, except for a malformed request, which keeps the 4xx status of WebFlux
     * (for example 405 or 415).
     */
    private static HttpStatusCode statusOf(ErrorCode code, Throwable error, ErrorText text) {
        if (code == ErrorCode.INVALID_REQUEST && error instanceof ResponseStatusException response) {
            return response.getStatusCode();
        }
        return text.status();
    }

    private static void log(ServerWebExchange exchange, ErrorCode code, Throwable error) {
        if (code == ErrorCode.INTERNAL_ERROR) {
            LOGGER.error("Unexpected error on {} {}", exchange.getRequest().getMethod(),
                    exchange.getRequest().getPath(), error);
        } else {
            LOGGER.debug("Request on {} {} rejected with {}: {}", exchange.getRequest().getMethod(),
                    exchange.getRequest().getPath(), code, error.getMessage());
        }
    }

    private static Map<ErrorCode, ErrorText> texts() {
        Map<ErrorCode, ErrorText> texts = new EnumMap<>(ErrorCode.class);
        texts.put(ErrorCode.INVALID_REQUEST, new ErrorText(HttpStatus.BAD_REQUEST, "Solicitud inválida",
                "La solicitud no tiene los datos esperados. Revisa la información e intenta de nuevo."));
        texts.put(ErrorCode.RESOURCE_NOT_FOUND, new ErrorText(HttpStatus.NOT_FOUND, "Recurso no encontrado",
                "Lo que buscas no existe o ya no está disponible."));
        texts.put(ErrorCode.IDEMPOTENCY_KEY_REUSED, new ErrorText(HttpStatus.CONFLICT,
                "Solicitud repetida con otros datos",
                "Este intento de guardado ya se usó con otros datos. Revisa la información y guarda de nuevo."));
        texts.put(ErrorCode.CONCURRENT_MODIFICATION, new ErrorText(HttpStatus.CONFLICT,
                "Registro modificado por otra persona",
                "Otra persona cambió este registro mientras lo editabas. Vuelve a cargarlo e intenta de nuevo."));
        texts.put(ErrorCode.PASSWORD_LINK_INVALID, new ErrorText(HttpStatus.BAD_REQUEST, "Enlace no válido",
                "Este enlace ya se usó o no es válido. Pide uno nuevo con \"Olvidé mi contraseña\"."));
        texts.put(ErrorCode.PASSWORD_LINK_EXPIRED, new ErrorText(HttpStatus.BAD_REQUEST, "Enlace vencido",
                "Este enlace ya venció. Pide uno nuevo con \"Olvidé mi contraseña\"."));
        texts.put(ErrorCode.PASSWORD_TOO_WEAK, new ErrorText(HttpStatus.BAD_REQUEST, "Contraseña insegura",
                "La contraseña debe tener entre 8 y 128 caracteres, con al menos una mayúscula, una minúscula,"
                        + " un número y un carácter especial."));
        texts.put(ErrorCode.INVALID_CREDENTIALS, new ErrorText(HttpStatus.UNAUTHORIZED,
                "Correo o contraseña incorrectos", "El correo o la contraseña no son correctos."));
        texts.put(ErrorCode.SESSION_INVALID, new ErrorText(HttpStatus.UNAUTHORIZED, "Sesión no válida",
                "Tu sesión terminó. Inicia sesión de nuevo."));
        texts.put(ErrorCode.ACCESS_DENIED, new ErrorText(HttpStatus.FORBIDDEN, "Sin permiso",
                "No tienes permiso para esta acción."));
        texts.put(ErrorCode.SITE_NAME_INVALID, new ErrorText(HttpStatus.BAD_REQUEST, "Nombre de sede no válido",
                "Escribe el nombre de la sede, de hasta 100 caracteres."));
        texts.put(ErrorCode.SITE_NAME_TAKEN, new ErrorText(HttpStatus.CONFLICT, "Nombre de sede repetido",
                "Ya existe una sede con ese nombre. Escribe otro."));
        texts.put(ErrorCode.ACTIVE_SITE_REQUIRED, new ErrorText(HttpStatus.BAD_REQUEST, "Falta la sede",
                "Elige la sede en la que estás trabajando e intenta de nuevo."));
        texts.put(ErrorCode.STORAGE_LOCATION_NAME_INVALID, new ErrorText(HttpStatus.BAD_REQUEST,
                "Nombre de almacenamiento no válido",
                "Escribe el nombre del almacenamiento, de hasta 100 caracteres."));
        texts.put(ErrorCode.STORAGE_CAPACITY_INVALID, new ErrorText(HttpStatus.BAD_REQUEST, "Capacidad no válida",
                "Escribe una capacidad mayor que 0, con hasta 3 decimales."));
        texts.put(ErrorCode.STORAGE_UNIT_INVALID, new ErrorText(HttpStatus.BAD_REQUEST, "Unidad no válida",
                "Elige una unidad de medida activa para el almacenamiento."));
        texts.put(ErrorCode.MEASUREMENT_UNIT_NAME_INVALID, new ErrorText(HttpStatus.BAD_REQUEST,
                "Nombre de unidad no válido", "Escribe el nombre de la unidad, de hasta 50 caracteres."));
        texts.put(ErrorCode.MEASUREMENT_UNIT_SYMBOL_INVALID, new ErrorText(HttpStatus.BAD_REQUEST,
                "Símbolo no válido", "Escribe el símbolo de la unidad, de hasta 10 caracteres."));
        texts.put(ErrorCode.MEASUREMENT_UNIT_NAME_TAKEN, new ErrorText(HttpStatus.CONFLICT,
                "Nombre de unidad repetido", "Ya existe una unidad con ese nombre. Escribe otro."));
        texts.put(ErrorCode.MEASUREMENT_UNIT_SYMBOL_TAKEN, new ErrorText(HttpStatus.CONFLICT, "Símbolo repetido",
                "Ya existe una unidad con ese símbolo. Escribe otro."));
        texts.put(ErrorCode.MEASUREMENT_UNIT_IN_USE, new ErrorText(HttpStatus.CONFLICT, "Unidad en uso",
                "Esta unidad la usa al menos un registro y no se puede eliminar. Puedes inhabilitarla."));
        texts.put(ErrorCode.INTERNAL_ERROR, new ErrorText(HttpStatus.INTERNAL_SERVER_ERROR, "Error inesperado",
                "Ocurrió un error inesperado. Intenta de nuevo y, si continúa, avisa al administrador."));
        return texts;
    }

    /**
     * Status and Spanish texts of one error code.
     */
    private record ErrorText(HttpStatus status, String title, String detail) {
    }
}
