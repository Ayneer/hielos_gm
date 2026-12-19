// ADR-008: molecule for the menu of three dots of a card (FR-ORG-002). Its button opens and closes
// a list of actions, with the look of a Bootstrap dropdown but without its JavaScript. It follows
// the disclosure pattern of the accessibility guides: the button tells whether the list is open,
// and the actions are buttons reached with Tab. Choosing one, Escape, a click outside or the focus
// leaving the menu closes it; Escape and choosing give the focus back to the button. The parent
// does the chosen action.

import {
  afterNextRender,
  Component,
  ElementRef,
  inject,
  Injector,
  input,
  output,
  signal,
  viewChild,
} from '@angular/core';
import { ActionMenuArgs } from '../../../arguments/action-menu.args';
import { ActionMenuItemArgs } from '../../../arguments/action-menu-item.args';

@Component({
  selector: 'app-action-menu',
  templateUrl: './action-menu.component.html',
  styleUrl: './action-menu.component.scss',
  host: {
    '(document:click)': 'closeFromOutside($event)',
    '(keydown.escape)': 'closeAndFocusButton()',
    '(focusout)': 'closeWhenFocusLeaves($event)',
  },
})
export class ActionMenuComponent {
  readonly args = input.required<ActionMenuArgs>();
  readonly choose = output<string>();

  protected readonly open = signal(false);

  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef);
  private readonly injector = inject(Injector);
  private readonly toggleButton = viewChild.required<ElementRef<HTMLButtonElement>>('toggleButton');

  protected toggle(): void {
    this.open.update((open) => !open);
    if (this.open()) {
      afterNextRender(
        () => this.host.nativeElement.querySelector<HTMLButtonElement>('.dropdown-item')?.focus(),
        { injector: this.injector },
      );
    }
  }

  protected chooseItem(item: ActionMenuItemArgs): void {
    this.closeAndFocusButton();
    this.choose.emit(item.id);
  }

  protected closeAndFocusButton(): void {
    this.open.set(false);
    this.toggleButton().nativeElement.focus();
  }

  /** The focus went out of the menu, as with Tab after the last action. */
  protected closeWhenFocusLeaves(event: FocusEvent): void {
    if (!this.contains(event.relatedTarget)) {
      this.open.set(false);
    }
  }

  protected closeFromOutside(event: Event): void {
    if (!this.contains(event.target)) {
      this.open.set(false);
    }
  }

  private contains(target: EventTarget | null): boolean {
    return target instanceof Node && this.host.nativeElement.contains(target);
  }
}
