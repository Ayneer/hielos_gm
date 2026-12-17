package co.hielosgm.usecase.organization.createorganization;

import co.hielosgm.model.organization.entity.Organization;
import co.hielosgm.model.organization.gateways.repository.OrganizationRepository;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

/**
 * FR-ACC-009: the installation creates the organization without a profile.
 */
class CreateOrganizationUseCaseTests {

    private static final Organization CREATED =
            new Organization(UUID.fromString("00000000-0000-0000-0000-0000000000c1"), null);

    @Test
    @DisplayName("FR-ACC-009: the organization is created without a name and gets its id from the database")
    void createsOrganizationWithoutProfile() {
        OrganizationRepository repository = () -> Mono.just(CREATED);

        StepVerifier.create(new CreateOrganizationUseCase(repository).execute())
                .expectNext(CREATED)
                .verifyComplete();
    }
}
