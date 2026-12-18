package co.hielosgm.model.organization.exception;

import static org.assertj.core.api.Assertions.assertThat;

import co.hielosgm.model.shared.enums.ErrorCode;
import co.hielosgm.model.shared.exception.BusinessRuleException;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * FR-ORG-003: the rules of the sites that the user can break carry their own stable codes.
 */
class SiteExceptionsTests {

    @Test
    @DisplayName("FR-ORG-003: an empty or too long site name carries the code SITE_NAME_INVALID")
    void invalidName() {
        BusinessRuleException error = new SiteNameInvalidException();

        assertThat(error.code()).isEqualTo(ErrorCode.SITE_NAME_INVALID);
        assertThat(error).hasMessage("The site name is empty or longer than 100 characters");
    }

    @Test
    @DisplayName("FR-ORG-003: a site name already used in the organization carries the code SITE_NAME_TAKEN")
    void takenName() {
        BusinessRuleException error = new SiteNameTakenException();

        assertThat(error.code()).isEqualTo(ErrorCode.SITE_NAME_TAKEN);
        assertThat(error).hasMessage("Another site of the organization has this name");
    }

    @Test
    @DisplayName("FR-ORG-003: a site that does not exist or is of another organization is not found")
    void notFound() {
        UUID site = UUID.fromString("00000000-0000-0000-0000-0000000000d1");
        BusinessRuleException error = new SiteNotFoundException(site);

        assertThat(error.code()).isEqualTo(ErrorCode.RESOURCE_NOT_FOUND);
        assertThat(error).hasMessage("The site " + site + " does not exist in the organization");
    }
}
