// FR-ACC-002: what ForgotPasswordPresenter asks its page to show. The page implements it and
// passes itself to the presenter (ADR-001, section 2).

export interface ForgotPasswordView {
  /** The request is on its way, or no longer: the page disables or enables Send. */
  showSending(sending: boolean): void;
  /** The backend accepted the request; the answer is the same whether the email exists or not. */
  showSent(): void;
  /** The request failed; the page keeps the email typed. */
  showError(message: string): void;
}
