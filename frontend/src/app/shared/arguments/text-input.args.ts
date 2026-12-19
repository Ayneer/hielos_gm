/** Inputs of TextInputComponent (ADR-008). */
export interface TextInputArgs {
  readonly id: string;
  readonly type: 'text' | 'email' | 'password';
  readonly value: string;
  readonly autocomplete?: string;
  readonly invalid?: boolean;
  /** Id of the message that describes the input, such as its error. */
  readonly describedBy?: string | null;
  /** The keyboard a phone shows: decimal for numbers with decimals (FR-ORG-002). */
  readonly inputMode?: 'decimal';
  /** A button sits at the end of the input, as the eye of a password field: leave it room. */
  readonly endButton?: boolean;
}
