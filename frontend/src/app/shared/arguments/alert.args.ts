/** Inputs of AlertComponent (ADR-008). */
export interface AlertArgs {
  /** Bootstrap tone: danger is an error that screen readers announce at once. */
  readonly tone: 'danger' | 'success' | 'warning' | 'info';
  /** Fills the width without rounded corners, as the strip without connection. */
  readonly strip?: boolean;
}
