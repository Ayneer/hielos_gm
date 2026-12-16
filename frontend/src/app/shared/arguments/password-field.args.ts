/** Inputs of PasswordFieldComponent (ADR-008). */
export interface PasswordFieldArgs {
  readonly id: string;
  readonly label: string;
  readonly value: string;
  /** new-password when the user creates one, current-password when signing in. */
  readonly autocomplete: 'new-password' | 'current-password';
  /** Message in Spanish under the field; the field shows as invalid while there is one. */
  readonly error?: string | null;
  /** Id of a text that describes the field, such as the list of password rules. */
  readonly describedBy?: string | null;
}
