package auditfixture.usecase.finance;

import auditfixture.model.finance.gateways.service.PaymentCheckpointService;
import auditfixture.model.finance.gateways.repository.PaymentRepository;
import co.hielosgm.usecase.audit.RecordAuditCommand;
import co.hielosgm.usecase.audit.RecordAuditUseCase;
import java.util.Map;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

/**
 * A sample financial correction: changes the amount of a payment and records it through the public
 * use case of the module audit, in one transaction.
 */
@Transactional
public class CorrectPaymentUseCase {

    static final String ACTION = "finance.correct-payment";

    private final PaymentRepository payments;
    private final PaymentCheckpointService checkpoints;
    private final RecordAuditUseCase recordAudit;

    public CorrectPaymentUseCase(PaymentRepository payments, PaymentCheckpointService checkpoints,
            RecordAuditUseCase recordAudit) {
        this.payments = payments;
        this.checkpoints = checkpoints;
        this.recordAudit = recordAudit;
    }

    public Mono<Void> execute(CorrectPaymentCommand command) {
        return payments.findAmount(command.paymentId())
                .flatMap(previous -> payments.updateAmount(command.paymentId(), command.amount())
                        .then(recordAudit.execute(new RecordAuditCommand("payment",
                                String.valueOf(command.paymentId()), ACTION, Map.of("amount", previous),
                                Map.of("amount", command.amount()), command.actorId(), command.reason()))))
                .then(checkpoints.afterAudit());
    }
}
