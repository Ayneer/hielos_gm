package co.hielosgm.usecase.access.requestpasswordrecovery;

import co.hielosgm.model.access.value.EmailAddressValue;

/**
 * FR-ACC-002: the email address of a user who asks for a new password link.
 *
 * @param email the address, already validated; it may belong to no user
 */
public record RequestPasswordRecoveryCommand(EmailAddressValue email) {
}
