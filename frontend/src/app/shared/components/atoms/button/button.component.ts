// ADR-008: atom for a button of touch size (at least 48 px, NFR-UX-003). While its action is in
// progress it cannot be pressed again, shows a spinner and may show another label.

import { Component, computed, input, output } from '@angular/core';
import { ButtonArgs } from '../../../arguments/button.args';

@Component({
  selector: 'app-button',
  templateUrl: './button.component.html',
  styleUrl: './button.component.scss',
})
export class ButtonComponent {
  readonly args = input.required<ButtonArgs>();
  readonly pressed = output<void>();
  protected readonly label = computed(() =>
    this.args().busy && this.args().busyLabel ? this.args().busyLabel : this.args().label,
  );

  protected press(): void {
    this.pressed.emit();
  }
}
