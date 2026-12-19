/** Inputs of FormFieldComponent (ADR-008). */
export interface FormFieldArgs {
  readonly id: string;
  readonly label: string;
  readonly type: 'text' | 'email';
  readonly value: string;
  readonly autocomplete?: string;
  /** The keyboard a phone shows: decimal for numbers with decimals (FR-ORG-002). */
  readonly inputMode?: 'decimal';
  /** Help in Spanish under the input, such as the format it expects (FR-ORG-002). */
  readonly hint?: string;
  /** Message in Spanish under the input; the input shows as invalid while there is one. */
  readonly error?: string | null;
}
