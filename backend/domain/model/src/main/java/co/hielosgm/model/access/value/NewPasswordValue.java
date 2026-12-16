package co.hielosgm.model.access.value;

import co.hielosgm.model.access.exception.PasswordTooWeakException;

/**
 * FR-ACC-002: a password that a user creates or changes, which follows the password rules: from
 * {@link #MIN_LENGTH} to {@link #MAX_LENGTH} characters, with at least one capital letter, one small
 * letter, one digit and one special character.
 *
 * <p>A special character is anything that is neither a letter nor a digit, the space included; a
 * letter with accent or tilde (Unicode letters such as U+00F1 or U+00C9) is a letter. The rules apply only when the
 * password is set, never when the user signs in. Its text is masked, like the typed password it wraps.
 *
 * @param password the password as the user typed it
 */
public record NewPasswordValue(RawPasswordValue password) {

    /** Fewest characters of a password. */
    public static final int MIN_LENGTH = 8;

    /** Most characters of a password, so that no huge text reaches the hash. */
    public static final int MAX_LENGTH = 128;

    /**
     * Rejects a typed password that breaks the password rules.
     *
     * @throws IllegalArgumentException if the typed password is missing
     * @throws PasswordTooWeakException if the password breaks a rule
     */
    public NewPasswordValue {
        if (password == null) {
            throw new IllegalArgumentException("A new password needs the typed password");
        }
        String text = password.value();
        int length = text.codePointCount(0, text.length());
        if (length < MIN_LENGTH || length > MAX_LENGTH) {
            throw new PasswordTooWeakException(
                    "it must have from " + MIN_LENGTH + " to " + MAX_LENGTH + " characters");
        }
        if (text.codePoints().noneMatch(Character::isUpperCase)) {
            throw new PasswordTooWeakException("it has no capital letter");
        }
        if (text.codePoints().noneMatch(Character::isLowerCase)) {
            throw new PasswordTooWeakException("it has no small letter");
        }
        if (text.codePoints().noneMatch(Character::isDigit)) {
            throw new PasswordTooWeakException("it has no digit");
        }
        if (text.codePoints().allMatch(Character::isLetterOrDigit)) {
            throw new PasswordTooWeakException("it has no special character");
        }
    }

    /**
     * Wraps a password as the user typed it, spaces included.
     *
     * @throws PasswordTooWeakException if the password is missing or breaks a rule
     */
    public static NewPasswordValue of(String typed) {
        if (typed == null || typed.isEmpty()) {
            throw new PasswordTooWeakException("it is missing");
        }
        return new NewPasswordValue(RawPasswordValue.of(typed));
    }
}
