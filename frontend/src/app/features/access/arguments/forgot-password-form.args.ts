/** Inputs of ForgotPasswordFormComponent (FR-ACC-002). */
export interface ForgotPasswordFormArgs {
  readonly email: string;
  readonly showInvalidEmail: boolean;
  /** The presenter allows sending and there is connection. */
  readonly canSend: boolean;
  readonly sending: boolean;
  readonly errorMessage: string | null;
}
