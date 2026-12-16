// ADR-008: atom that shows a short message with a Bootstrap tone. An error (danger) has the role
// alert, so screen readers read it as soon as it appears; the other tones do not interrupt.

import { Component, computed, input } from '@angular/core';
import { AlertArgs } from '../../../arguments/alert.args';

@Component({
  selector: 'app-alert',
  templateUrl: './alert.component.html',
  styleUrl: './alert.component.scss',
})
export class AlertComponent {
  readonly args = input.required<AlertArgs>();
  protected readonly role = computed(() => (this.args().tone === 'danger' ? 'alert' : null));
}
