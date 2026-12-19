import { Component, signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { StorageLocationEditArgs } from '../../../arguments/storage-location-edit.args';
import { StorageLocationEditFormComponent } from './storage-location-edit-form.component';

// FR-ORG-002: the form to edit the name and the capacity of a storage location; its unit is not
// edited. It goes inside the modal of the page, so it ends with Cancel and Save. The page keeps
// the state and decides whether to save.

const editing: StorageLocationEditArgs = {
  storageLocationId: 'l-1',
  name: 'Congelador A',
  nameError: null,
  capacity: '1.500,25',
  capacityError: null,
  errorMessage: null,
  canSave: true,
  saving: false,
};

@Component({
  imports: [StorageLocationEditFormComponent],
  template: `<app-storage-location-edit-form
    [args]="args()"
    (nameChange)="record('name', $event)"
    (capacityChange)="record('capacity', $event)"
    (save)="record('save', '')"
    (cancelEdit)="record('cancel', '')"
  />`,
})
class HostComponent {
  readonly args = signal<StorageLocationEditArgs>(editing);
  readonly events: [string, string][] = [];

  record(name: string, value: string): void {
    this.events.push([name, value]);
  }
}

describe('FR-ORG-002 StorageLocationEditFormComponent', () => {
  function render(args: Partial<StorageLocationEditArgs> = {}) {
    const fixture = TestBed.createComponent(HostComponent);
    fixture.componentInstance.args.set({ ...editing, ...args });
    fixture.detectChanges();
    return { fixture, element: fixture.nativeElement as HTMLElement };
  }

  function actions(element: HTMLElement): HTMLButtonElement[] {
    return Array.from(element.querySelectorAll('.app-storage-location-edit-form-actions button'));
  }

  it('FR-ORG-002 shows the name and the capacity in Colombian format, and tells each change', () => {
    const { fixture, element } = render();
    const name = element.querySelector('#storage-location-name-l-1') as HTMLInputElement;
    const capacity = element.querySelector('#storage-location-capacity-l-1') as HTMLInputElement;

    expect(name.value).toBe('Congelador A');
    expect(capacity.value).toBe('1.500,25');
    expect(capacity.getAttribute('inputmode')).toBe('decimal');
    name.value = 'Congelador B';
    name.dispatchEvent(new Event('input'));
    capacity.value = '300';
    capacity.dispatchEvent(new Event('input'));

    expect(fixture.componentInstance.events).toEqual([
      ['name', 'Congelador B'],
      ['capacity', '300'],
    ]);
  });

  it('FR-ORG-002 ends with Cancel and Save, and asks the page to save without the browser', () => {
    const { fixture, element } = render();
    const submit = new Event('submit', { cancelable: true });

    expect(actions(element).map((button) => [button.textContent?.trim(), button.type])).toEqual([
      ['Cancelar', 'button'],
      ['Guardar', 'submit'],
    ]);
    element.querySelector('form')?.dispatchEvent(submit);
    actions(element)[0].click();

    expect(submit.defaultPrevented).toBe(true);
    expect(fixture.componentInstance.events).toEqual([
      ['save', ''],
      ['cancel', ''],
    ]);
  });

  it('FR-ORG-002 shows the errors of the edit and waits while saving', () => {
    const { element } = render({
      nameError: 'Nombre no válido.',
      capacityError: 'Capacidad no válida.',
      errorMessage: 'No hay conexión.',
      saving: true,
    });

    expect(element.querySelector('#storage-location-name-l-1-error')?.textContent?.trim()).toBe(
      'Nombre no válido.',
    );
    expect(element.querySelector('#storage-location-capacity-l-1-error')?.textContent?.trim()).toBe(
      'Capacidad no válida.',
    );
    expect(element.querySelector('[role="alert"]')?.textContent?.trim()).toBe('No hay conexión.');
    expect(actions(element)[0].disabled).toBe(true);
    expect(actions(element)[1].textContent).toContain('Guardando…');
  });

  it('FR-ORG-002 disables Save until the page allows it', () => {
    expect(actions(render({ canSave: false }).element)[1].disabled).toBe(true);
  });
});
