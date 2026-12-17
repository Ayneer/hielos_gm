/** Inputs of IconButtonComponent (ADR-008). */
export interface IconButtonArgs {
  /** The drawing of the button; each name has its own shape. */
  readonly icon: 'eye' | 'eye-off';
  /** Name for screen readers, required because the button has no visible text. */
  readonly accessibleName: string;
  readonly disabled?: boolean;
  /** For a button that switches something on and off, such as showing a password. */
  readonly pressed?: boolean;
  /** Id of the element that the button changes. */
  readonly controls?: string;
}
