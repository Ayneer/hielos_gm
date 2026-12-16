/** Inputs of FormFieldComponent (ADR-008). */
export interface FormFieldArgs {
  readonly id: string;
  readonly label: string;
  readonly type: 'text' | 'email';
  readonly value: string;
  readonly autocomplete?: string;
  /** Message in Spanish under the input; the input shows as invalid while there is one. */
  readonly error?: string | null;
}
