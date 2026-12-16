// FR-ACC-002: a password that a user creates or resets, with the same rules as NewPasswordValue in
// the backend: from 8 to 128 characters, with at least one capital letter, one small letter, one
// digit and one special character. A special character is anything that is neither a letter nor a
// digit, the space included; ñ and accented letters are letters. Characters are counted as Unicode
// code points, like the backend, so an emoji is one character.
//
// The screen checks the rules while the user types; the backend checks them again and answers
// PASSWORD_TOO_WEAK if they fail. The password travels as RawPassword (NFR-SEC-001).

import { PasswordRule } from './password-rule.model';
import { RawPassword } from './raw-password.model';

export class NewPassword {
  /** Fewest characters of a password. */
  static readonly MIN_LENGTH = 8;

  /** Most characters of a password. */
  static readonly MAX_LENGTH = 128;

  private static readonly CAPITAL_LETTER = /\p{Uppercase}/u;
  private static readonly SMALL_LETTER = /\p{Lowercase}/u;
  private static readonly DIGIT = /\p{Nd}/u;
  private static readonly SPECIAL_CHARACTER = /[^\p{L}\p{Nd}]/u;

  private constructor(readonly password: RawPassword) {}

  /** The rules that the typed text breaks, in the order of PasswordRule; empty if it follows all. */
  static unmetRules(text: string): PasswordRule[] {
    const length = Array.from(text).length;
    const checks: [PasswordRule, boolean][] = [
      [PasswordRule.LENGTH, length >= NewPassword.MIN_LENGTH && length <= NewPassword.MAX_LENGTH],
      [PasswordRule.CAPITAL_LETTER, NewPassword.CAPITAL_LETTER.test(text)],
      [PasswordRule.SMALL_LETTER, NewPassword.SMALL_LETTER.test(text)],
      [PasswordRule.DIGIT, NewPassword.DIGIT.test(text)],
      [PasswordRule.SPECIAL_CHARACTER, NewPassword.SPECIAL_CHARACTER.test(text)],
    ];
    return checks.filter(([, met]) => !met).map(([rule]) => rule);
  }

  /** Wraps a typed password that follows every rule. */
  static of(text: string): NewPassword {
    const unmet = NewPassword.unmetRules(text);
    if (unmet.length > 0) {
      throw new Error(`The password breaks the rules: ${unmet.join(', ')}.`);
    }
    return new NewPassword(RawPassword.of(text));
  }
}
