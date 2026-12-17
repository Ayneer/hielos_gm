// ADR-008: atom for a text input. It shows the value it receives and tells each change; the
// parent keeps the value, so the screen state lives in its presenter.

import { Component, input, output } from '@angular/core';
import { TextInputArgs } from '../../../arguments/text-input.args';

@Component({
  selector: 'app-text-input',
  templateUrl: './text-input.component.html',
  styleUrl: './text-input.component.scss',
})
export class TextInputComponent {
  readonly args = input.required<TextInputArgs>();
  readonly valueChange = output<string>();

  protected changeValue(event: Event): void {
    this.valueChange.emit((event.target as HTMLInputElement).value);
  }
}
