// FR-ACC-001: what SignInPresenter asks its page to show. The page implements it and passes
// itself to the presenter (ADR-001, section 2).

export interface SignInView {
  /** The attempt is on its way, or no longer: the page disables or enables Sign in. */
  showSigningIn(signingIn: boolean): void;
  /**
   * The backend opened the session; the page leaves for the main screen and stays signing in
   * until it opens (FR-ACC-003).
   */
  showSignedIn(): void;
  /** The backend rejected the credentials; the page keeps the email and clears the password. */
  showRejected(message: string): void;
  /** The attempt failed for another reason; the page keeps what was typed. */
  showError(message: string): void;
}
