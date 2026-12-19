import { Component, signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { StorageLocationFormArgs } from '../../../arguments/storage-location-form.args';
import { StorageLocationFormComponent } from './storage-location-form.component';

// FR-ORG-002: the form of a new storage location of the active site: its name, its unit (kg, the
// only one of the business) and its capacity, the message of a failure and Create. The page keeps
// the state and decides whether to create. It goes inside the modal of the page, so it ends with
// Cancel and Create.

const empty: StorageLocationFormArgs = {
  name: '',
  nameError: null,
  capacity: '',
  capacityError: null,
  errorMessage: null,
  canCreate: false,
  creating: false,
};

@Component({
  imports: [StorageLocationFormComponent],
  template: `<app-storage-location-form
    [args]="args()"
    (nameChange)="record('name', $event)"
    (capacityChange)="record('capacity', $event)"
    (create)="record('create', '')"
    (cancelCreate)="record('cancel', '')"
  />`,
})
class HostComponent {
  readonly args = signal<StorageLocationFormArgs>(empty);
  readonly events: [string, string][] = [];

  record(name: string, value: string): void {
    this.events.push([name, value]);
  }
}

describe('FR-ORG-002 StorageLocationFormComponent', () => {
  function render(args: Partial<StorageLocationFormArgs> = {}) {
    const fixture = TestBed.createComponent(HostComponent);
    fixture.componentInstance.args.set({ ...empty, ...args });
    fixture.detectChanges();
    return { fixture, element: fixture.nativeElement as HTMLElement };
  }

  it('FR-ORG-002 labels the name, the unit and the capacity in Spanish', () => {
    const { element } = render();

    const labels = Array.from(element.querySelectorAll('label')).map((label) =>
      label.textContent?.trim(),
    );
    expect(labels).toEqual(['Nombre del almacenamiento', 'Unidad', 'Capacidad (kg)']);
    const unit = element.querySelector('select#new-storage-location-unit') as HTMLSelectElement;
    expect(
      Array.from(unit.options).map((option) => [option.value, option.textContent?.trim()]),
    ).toEqual([['KG', 'kg']]);
    const capacity = element.querySelector('#new-storage-location-capacity') as HTMLInputElement;
    expect(capacity.getAttribute('inputmode')).toBe('decimal');
    expect(element.querySelector('#new-storage-location-capacity-hint')?.textContent?.trim()).toBe(
      'Usa coma para los decimales, por ejemplo 1.500,5.',
    );
  });

  it('FR-ORG-002 tells each change of the name and of the capacity', () => {
    const { fixture, element } = render();
    const name = element.querySelector('#new-storage-location-name') as HTMLInputElement;
    const capacity = element.querySelector('#new-storage-location-capacity') as HTMLInputElement;

    name.value = 'Congelador 1';
    name.dispatchEvent(new Event('input'));
    capacity.value = '1.500';
    capacity.dispatchEvent(new Event('input'));

    expect(fixture.componentInstance.events).toEqual([
      ['name', 'Congelador 1'],
      ['capacity', '1.500'],
    ]);
  });

  it('FR-ORG-002 asks the page to create without letting the browser send the form', () => {
    const { fixture, element } = render({ canCreate: true });
    const submit = new Event('submit', { cancelable: true });

    element.querySelector('form')?.dispatchEvent(submit);

    expect(submit.defaultPrevented).toBe(true);
    expect(fixture.componentInstance.events).toEqual([['create', '']]);
  });

  it('FR-ORG-002 shows the errors of each field and of the form', () => {
    const { element } = render({
      nameError: 'Nombre no válido.',
      capacityError: 'Capacidad no válida.',
      errorMessage: 'No tienes permiso para esta acción.',
    });

    expect(element.querySelector('#new-storage-location-name-error')?.textContent?.trim()).toBe(
      'Nombre no válido.',
    );
    expect(element.querySelector('#new-storage-location-capacity-error')?.textContent?.trim()).toBe(
      'Capacidad no válida.',
    );
    expect(element.querySelector('[role="alert"]')?.textContent?.trim()).toBe(
      'No tienes permiso para esta acción.',
    );
  });

  it('FR-ORG-002 disables Create until the page allows it and while creating', () => {
    const create = (element: HTMLElement) =>
      element.querySelector('button[type="submit"]') as HTMLButtonElement;

    expect(create(render().element).disabled).toBe(true);
    expect(create(render({ canCreate: true }).element).disabled).toBe(false);
    expect(create(render({ canCreate: true, creating: true }).element).textContent).toContain(
      'Creando…',
    );
  });

  it('FR-ORG-002 ends with Cancel and Create, and Cancel never sends the form', () => {
    const { fixture, element } = render({ canCreate: true });
    const buttons = Array.from(
      element.querySelectorAll('.app-storage-location-form-actions button'),
    ) as HTMLButtonElement[];

    expect(buttons.map((button) => [button.textContent?.trim(), button.type])).toEqual([
      ['Cancelar', 'button'],
      ['Crear', 'submit'],
    ]);
    buttons[0].click();

    expect(fixture.componentInstance.events).toEqual([['cancel', '']]);
  });
});
