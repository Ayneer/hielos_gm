// FR-ACC-002: each rule of the password policy (NewPasswordValue in the backend), in the order the
// screen lists them. The screen shows its own Spanish text for each one.

/** A rule that a new password must follow. */
export enum PasswordRule {
  LENGTH = 'LENGTH',
  CAPITAL_LETTER = 'CAPITAL_LETTER',
  SMALL_LETTER = 'SMALL_LETTER',
  DIGIT = 'DIGIT',
  SPECIAL_CHARACTER = 'SPECIAL_CHARACTER',
}
