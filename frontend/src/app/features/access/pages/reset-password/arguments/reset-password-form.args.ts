import { PasswordRule } from '../../../shared/model/password-rule.model';

/** Inputs of ResetPasswordFormComponent (FR-ACC-002). */
export interface ResetPasswordFormArgs {
  readonly password: string;
  readonly confirmation: string;
  readonly unmetRules: readonly PasswordRule[];
  readonly showMismatch: boolean;
  /** The presenter allows saving and there is connection. */
  readonly canSave: boolean;
  readonly saving: boolean;
  readonly errorMessage: string | null;
}
