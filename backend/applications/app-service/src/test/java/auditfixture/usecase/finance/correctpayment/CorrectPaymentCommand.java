package auditfixture.usecase.finance.correctpayment;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Corrects the amount of a sample payment.
 *
 * @param paymentId the payment
 * @param amount the corrected amount
 * @param actorId the user who corrects it; it comes from the session once there is one
 * @param reason why it is corrected
 */
public record CorrectPaymentCommand(long paymentId, BigDecimal amount, UUID actorId, String reason) {
}
