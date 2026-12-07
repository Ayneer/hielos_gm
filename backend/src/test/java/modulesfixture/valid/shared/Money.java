package modulesfixture.valid.shared;

import java.math.BigDecimal;

/**
 * Shared amount type that every module may use.
 */
public record Money(BigDecimal amount) {
}
