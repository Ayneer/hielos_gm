// ADR-008: atom for a button of touch size (48 px on a touch screen, NFR-UX-003), with an optional
// icon of Bootstrap Icons before its label. While its action is in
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
