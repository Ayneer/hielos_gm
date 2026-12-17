package co.hielosgm.usecase.organization.createorganization;

import co.hielosgm.model.organization.entity.Organization;
import co.hielosgm.model.organization.gateways.repository.OrganizationRepository;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

/**
 * FR-ACC-009: creates the organization of a new installation, without a profile; the business profile
 * is completed later (FR-ORG-004).
 *
 * <p>Call it inside the transaction of the provisioning, which joins this one.
 */
@Transactional
public class CreateOrganizationUseCase {

    private final OrganizationRepository organizationsRepository;

    public CreateOrganizationUseCase(OrganizationRepository organizationsRepository) {
        this.organizationsRepository = organizationsRepository;
    }

    /**
     * Creates the organization.
     *
     * @return the organization with the id that the database gave it
     */
    public Mono<Organization> execute() {
        return organizationsRepository.createWithoutProfile();
    }
}
