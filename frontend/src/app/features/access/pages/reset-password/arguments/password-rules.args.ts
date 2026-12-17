import { PasswordRule } from '../../../shared/model/password-rule.model';

/** Inputs of PasswordRulesComponent (FR-ACC-002). */
export interface PasswordRulesArgs {
  /** Id of the list, so that the password field can point to it. */
  readonly id: string;
  readonly unmetRules: readonly PasswordRule[];
}
