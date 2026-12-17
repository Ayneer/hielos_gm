package co.hielosgm.usecase.access.signin;

import co.hielosgm.model.access.value.EmailAddressValue;
import co.hielosgm.model.access.value.RawPasswordValue;

/**
 * FR-ACC-001: the email and the password that a user typed to sign in.
 *
 * @param email the address of the user, normalized
 * @param password the password exactly as typed; it prints as {@code ***} and is never stored
 */
public record SignInCommand(EmailAddressValue email, RawPasswordValue password) {
}
