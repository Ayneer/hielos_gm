/** One action of ActionMenuComponent (ADR-008). */
export interface ActionMenuItemArgs {
  /** Tells the parent which action the user chose. */
  readonly id: string;
  readonly label: string;
  /** Name of a Bootstrap Icons icon shown before the label, without the `bi-` prefix. */
  readonly icon: 'pencil';
  readonly disabled?: boolean;
}
