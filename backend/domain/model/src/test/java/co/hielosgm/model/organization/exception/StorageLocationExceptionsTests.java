package co.hielosgm.model.organization.exception;

import static org.assertj.core.api.Assertions.assertThat;

import co.hielosgm.model.shared.enums.ErrorCode;
import co.hielosgm.model.shared.exception.BusinessRuleException;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * FR-ORG-002: the rules of the storage locations that the user can break carry their own stable codes.
 */
class StorageLocationExceptionsTests {

    @Test
    @DisplayName("FR-ORG-002: an empty or too long storage location name carries its own code")
    void invalidName() {
        BusinessRuleException error = new StorageLocationNameInvalidException();

        assertThat(error.code()).isEqualTo(ErrorCode.STORAGE_LOCATION_NAME_INVALID);
        assertThat(error).hasMessage("The storage location name is empty or longer than 100 characters");
    }

    @Test
    @DisplayName("FR-ORG-002: a wrong capacity carries the code STORAGE_CAPACITY_INVALID")
    void invalidCapacity() {
        BusinessRuleException error = new StorageCapacityInvalidException();

        assertThat(error.code()).isEqualTo(ErrorCode.STORAGE_CAPACITY_INVALID);
        assertThat(error).hasMessage(
                "The capacity is missing, not greater than zero, with more than 3 decimals or too large");
    }

    @Test
    @DisplayName("FR-CAT-004: a missing, foreign or disabled unit carries the code STORAGE_UNIT_INVALID")
    void invalidUnit() {
        BusinessRuleException error = new StorageUnitInvalidException();

        assertThat(error.code()).isEqualTo(ErrorCode.STORAGE_UNIT_INVALID);
        assertThat(error).hasMessage(
                "The unit of the storage location is missing, not of the organization or disabled");
    }

    @Test
    @DisplayName("FR-ORG-002: a storage location of another site or organization is not found")
    void notFound() {
        UUID location = UUID.fromString("00000000-0000-0000-0000-0000000000e1");
        BusinessRuleException error = new StorageLocationNotFoundException(location);

        assertThat(error.code()).isEqualTo(ErrorCode.RESOURCE_NOT_FOUND);
        assertThat(error).hasMessage("The storage location " + location + " does not exist in the active site");
    }
}
