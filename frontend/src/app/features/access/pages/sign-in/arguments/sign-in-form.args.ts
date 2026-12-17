/** Inputs of SignInFormComponent (FR-ACC-001). */
export interface SignInFormArgs {
  readonly email: string;
  readonly password: string;
  readonly showInvalidEmail: boolean;
  /** The page allows signing in and there is connection. */
  readonly canSignIn: boolean;
  readonly signingIn: boolean;
  readonly errorMessage: string | null;
}
