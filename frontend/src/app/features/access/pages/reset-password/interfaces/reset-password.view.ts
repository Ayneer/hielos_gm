// FR-ACC-002 and FR-ACC-009: what ResetPasswordPresenter asks its page to show. The page
// implements it and passes itself to the presenter (ADR-001, section 2).

export interface ResetPasswordView {
  /** The password is on its way, or no longer: the page disables or enables Save. */
  showSaving(saving: boolean): void;
  /** The backend saved the password. */
  showSaved(): void;
  /** The link is used, unknown or expired; the message is the detail of the backend. */
  showLinkRejected(message: string): void;
  /** Any other failure; the page keeps what was typed. */
  showError(message: string): void;
}
