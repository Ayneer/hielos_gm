package modulesfixture.valid.entrypoint.api.shared;

import modulesfixture.valid.model.shared.value.MoneyValue;
import org.springframework.web.reactive.function.server.ServerRequest;

/**
 * Helper shared by the handlers of every module; it may use the shared model and any library.
 */
public final class PathValues {

    private PathValues() {
    }

    public static String productId(ServerRequest request) {
        return request.pathVariable("productId");
    }

    public static String text(MoneyValue money) {
        return money.amount().toPlainString();
    }
}
