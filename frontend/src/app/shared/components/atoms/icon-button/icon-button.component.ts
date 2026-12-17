// ADR-008: atom for a button with only an icon, of touch size (at least 48 px, NFR-UX-003), such
// as the eye of a password field. It never sends the form that holds it; its name for screen
// readers comes in its arguments because it has no visible text.

import { Component, computed, input, output } from '@angular/core';
import { IconButtonArgs } from '../../../arguments/icon-button.args';

@Component({
  selector: 'app-icon-button',
  templateUrl: './icon-button.component.html',
  styleUrl: './icon-button.component.scss',
})
export class IconButtonComponent {
  /** Outline paths of each icon, drawn on a 24 × 24 grid. */
  private static readonly PATHS: Readonly<Record<IconButtonArgs['icon'], readonly string[]>> = {
    eye: ['M2 12s3.6-7 10-7 10 7 10 7-3.6 7-10 7S2 12 2 12z', 'M12 9a3 3 0 1 0 0 6 3 3 0 0 0 0-6z'],
    'eye-off': [
      'M10.6 5.1A10 10 0 0 1 12 5c6.4 0 10 7 10 7a17 17 0 0 1-2.6 3.5',
      'M6.6 6.6A17 17 0 0 0 2 12s3.6 7 10 7a9.6 9.6 0 0 0 5.4-1.6',
      'M9.9 9.9a3 3 0 0 0 4.2 4.2',
      'M3 3l18 18',
    ],
  };

  readonly args = input.required<IconButtonArgs>();
  readonly pressed = output<void>();

  protected readonly paths = computed(() => IconButtonComponent.PATHS[this.args().icon]);

  protected press(): void {
    this.pressed.emit();
  }
}
