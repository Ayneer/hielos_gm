/** Inputs of ModalComponent (ADR-008). */
export interface ModalArgs {
  /** Id of the dialog; its title takes `<id>-title`. */
  readonly id: string;
  readonly title: string;
  /** The parent keeps whether the modal is open. */
  readonly open: boolean;
}
