package auditfixture.usecase.finance.correctpayment;

import auditfixture.model.finance.gateways.service.PaymentCheckpointService;
import auditfixture.model.finance.gateways.repository.PaymentRepository;
import co.hielosgm.usecase.audit.recordaudit.RecordAuditCommand;
import co.hielosgm.usecase.audit.recordaudit.RecordAuditUseCase;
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

    private final PaymentRepository paymentsRepository;
    private final PaymentCheckpointService checkpointsService;
    private final RecordAuditUseCase recordAuditUseCase;

    public CorrectPaymentUseCase(PaymentRepository paymentsRepository, PaymentCheckpointService checkpointsService,
            RecordAuditUseCase recordAuditUseCase) {
        this.paymentsRepository = paymentsRepository;
        this.checkpointsService = checkpointsService;
        this.recordAuditUseCase = recordAuditUseCase;
    }

    public Mono<Void> execute(CorrectPaymentCommand command) {
        return paymentsRepository.findAmount(command.paymentId())
                .flatMap(previous -> paymentsRepository.updateAmount(command.paymentId(), command.amount())
                        .then(recordAuditUseCase.execute(new RecordAuditCommand("payment",
                                String.valueOf(command.paymentId()), ACTION, Map.of("amount", previous),
                                Map.of("amount", command.amount()), command.actorId(), command.reason()))))
                .then(checkpointsService.afterAudit());
    }
}
