import { ActionMenuItemArgs } from './action-menu-item.args';

/** Inputs of ActionMenuComponent (ADR-008). */
export interface ActionMenuArgs {
  /** Id of the list of actions; the button takes `<id>-button`. */
  readonly id: string;
  /** Name of the button for screen readers, which shows only three dots. */
  readonly accessibleName: string;
  readonly items: readonly ActionMenuItemArgs[];
}
