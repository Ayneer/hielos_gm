/** Inputs of ButtonComponent (ADR-008). */
export interface ButtonArgs {
  readonly label: string;
  /** submit sends the form that holds the button; button only tells that it was pressed. */
  readonly type: 'submit' | 'button';
  /** Bootstrap look; primary by default. */
  readonly look?: 'primary' | 'outline-secondary';
  /** Name of a Bootstrap Icons icon shown before the label, without the `bi-` prefix. */
  readonly icon?: 'plus-lg';
  readonly disabled?: boolean;
  /** The action is in progress: the button cannot be pressed and shows busyLabel. */
  readonly busy?: boolean;
  readonly busyLabel?: string;
  /** Name for screen readers when the label alone is not enough. */
  readonly accessibleName?: string;
  /** For a button that switches something on and off, such as showing a password. */
  readonly pressed?: boolean;
  /** Id of the element that the button changes. */
  readonly controls?: string;
}
