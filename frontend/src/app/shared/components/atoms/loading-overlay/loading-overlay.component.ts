// FR-ACC-003: atom that covers the whole screen while an action that ends the screen is on its
// way, such as signing out. It shows a spinner with the message of the action, announces it to
// screen readers and takes every pointer event; the layout that shows it also makes the rest of
// the screen inert, so the keyboard cannot reach it either.

import { Component, input } from '@angular/core';
import { LoadingOverlayArgs } from '../../../arguments/loading-overlay.args';

@Component({
  selector: 'app-loading-overlay',
  templateUrl: './loading-overlay.component.html',
  styleUrl: './loading-overlay.component.scss',
})
export class LoadingOverlayComponent {
  readonly args = input.required<LoadingOverlayArgs>();
}
