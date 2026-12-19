import { Component, signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { ModalArgs } from '../../../arguments/modal.args';
import { ModalComponent } from './modal.component';

// FR-ORG-002 (ADR-008): a modal window on the native dialog of the browser, with the look of a
// Bootstrap modal. The parent keeps whether it is open; the modal tells when the user asks to
// close it, with its X or with Escape.

@Component({
  imports: [ModalComponent],
  template: `<app-modal [args]="args()" (dismiss)="dismissed = dismissed + 1">
    <p class="app-content">Contenido</p>
  </app-modal>`,
})
class HostComponent {
  readonly args = signal<ModalArgs>({ id: 'new-thing', title: 'Nuevo', open: false });
  dismissed = 0;
}

describe('FR-ORG-002 ModalComponent', () => {
  // jsdom has the dialog element but not its methods; these follow what the browser does.
  let showModal: jest.Mock;
  let close: jest.Mock;

  beforeEach(() => {
    showModal = jest.fn(function (this: HTMLDialogElement) {
      this.setAttribute('open', '');
    });
    close = jest.fn(function (this: HTMLDialogElement) {
      this.removeAttribute('open');
    });
    HTMLDialogElement.prototype.showModal = showModal;
    HTMLDialogElement.prototype.close = close;
  });

  function render(args: Partial<ModalArgs> = {}) {
    const fixture = TestBed.createComponent(HostComponent);
    fixture.componentInstance.args.update((current) => ({ ...current, ...args }));
    fixture.detectChanges();
    const element = fixture.nativeElement as HTMLElement;
    const dialog = element.querySelector('dialog') as HTMLDialogElement;
    return { fixture, element, dialog };
  }

  it('FR-ORG-002 stays closed until the parent opens it', () => {
    const { dialog } = render();

    expect(dialog.open).toBe(false);
    expect(showModal).not.toHaveBeenCalled();
  });

  it('FR-ORG-002 opens as a modal with its title and the content of the parent', () => {
    const { dialog } = render({ open: true });

    expect(showModal).toHaveBeenCalledTimes(1);
    expect(dialog.open).toBe(true);
    expect(dialog.id).toBe('new-thing');
    const title = dialog.querySelector('#new-thing-title');
    expect(title?.textContent?.trim()).toBe('Nuevo');
    expect(dialog.getAttribute('aria-labelledby')).toBe('new-thing-title');
    expect(dialog.querySelector('.modal-body .app-content')?.textContent).toBe('Contenido');
  });

  it('FR-ORG-002 does not open again when it is already open', () => {
    const { fixture } = render({ open: true });

    fixture.componentInstance.args.update((current) => ({ ...current, title: 'Otro' }));
    fixture.detectChanges();

    expect(showModal).toHaveBeenCalledTimes(1);
  });

  it('FR-ORG-002 closes when the parent closes it', () => {
    const { fixture, dialog } = render({ open: true });

    fixture.componentInstance.args.update((current) => ({ ...current, open: false }));
    fixture.detectChanges();

    expect(close).toHaveBeenCalledTimes(1);
    expect(dialog.open).toBe(false);
  });

  it('FR-ORG-002 asks the parent to close it with its X, named for screen readers', () => {
    const { fixture, dialog } = render({ open: true });
    const button = dialog.querySelector('button.btn-close') as HTMLButtonElement;

    button.click();

    expect(button.type).toBe('button');
    expect(button.getAttribute('aria-label')).toBe('Cerrar');
    expect(fixture.componentInstance.dismissed).toBe(1);
    expect(close).not.toHaveBeenCalled();
  });

  it('FR-ORG-002 asks the parent to close it with Escape, without closing by itself', () => {
    const { fixture, dialog } = render({ open: true });
    const cancel = new Event('cancel', { cancelable: true });

    dialog.dispatchEvent(cancel);

    expect(cancel.defaultPrevented).toBe(true);
    expect(fixture.componentInstance.dismissed).toBe(1);
    expect(dialog.open).toBe(true);
  });
});
