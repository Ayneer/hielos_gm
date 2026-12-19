// ADR-008: molecule for a modal window, such as the form of a new record (FR-ORG-002). It uses the
// dialog element of the browser, which keeps the focus inside, darkens the page behind and closes
// with Escape, with the look of a Bootstrap modal. The parent keeps whether it is open: the modal
// only tells when the user asks to close it, with its X or with Escape, so the parent decides
// what happens to the data typed in it.

import { Component, effect, ElementRef, input, output, viewChild } from '@angular/core';
import { ModalArgs } from '../../../arguments/modal.args';

@Component({
  selector: 'app-modal',
  templateUrl: './modal.component.html',
  styleUrl: './modal.component.scss',
})
export class ModalComponent {
  readonly args = input.required<ModalArgs>();
  readonly dismiss = output<void>();

  private readonly dialog = viewChild.required<ElementRef<HTMLDialogElement>>('dialog');

  constructor() {
    effect(() => {
      const dialog = this.dialog().nativeElement;
      const open = this.args().open;
      if (open && !dialog.open) {
        dialog.showModal();
      } else if (!open && dialog.open) {
        dialog.close();
      }
    });
  }

  /** Escape: the browser would close the dialog by itself; the parent decides instead. */
  protected cancel(event: Event): void {
    event.preventDefault();
    this.dismiss.emit();
  }

  protected close(): void {
    this.dismiss.emit();
  }
}
