/** Inputs of TextInputComponent (ADR-008). */
export interface TextInputArgs {
  readonly id: string;
  readonly type: 'text' | 'email' | 'password';
  readonly value: string;
  readonly autocomplete?: string;
  readonly invalid?: boolean;
  /** Id of the message that describes the input, such as its error. */
  readonly describedBy?: string | null;
}
