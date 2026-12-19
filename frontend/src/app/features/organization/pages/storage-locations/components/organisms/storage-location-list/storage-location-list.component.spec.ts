import { Component, signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { StorageLocationListArgs } from '../../../arguments/storage-location-list.args';
import { InventoryUnit } from '../../../model/inventory-unit.model';
import { StorageLocation } from '../../../model/storage-location.model';
import { StorageLocationStatus } from '../../../model/storage-location-status.model';
import { StorageLocationListComponent } from './storage-location-list.component';

// FR-ORG-002: the storage locations of the active site as cards (choice of the owner, 2026-12-19).
// Each card has the name, the capacity in Colombian format and its unit, a menu of three dots with
// its actions, and a bar of what is stored against the capacity: green, amber from 80 % and red
// with a warning above it. What is stored comes with the inventory (FR-INV-004); until then the
// page gives none and every storage location shows 0. The page keeps the state.

const freezer = new StorageLocation(
  'l-1',
  's-1',
  'Congelador 1',
  InventoryUnit.KG,
  '1500.250',
  StorageLocationStatus.ACTIVE,
  0,
);
const coldRoom = new StorageLocation(
  'l-2',
  's-1',
  'Cámara',
  InventoryUnit.KG,
  '204.000',
  StorageLocationStatus.ACTIVE,
  0,
);

const listed: StorageLocationListArgs = {
  locations: [freezer, coldRoom],
  stored: {},
  loading: false,
  canEdit: true,
};

@Component({
  imports: [StorageLocationListComponent],
  template: `<app-storage-location-list [args]="args()" (edit)="edited.push($event.id)" />`,
})
class HostComponent {
  readonly args = signal<StorageLocationListArgs>(listed);
  readonly edited: string[] = [];
}

describe('FR-ORG-002 StorageLocationListComponent', () => {
  function render(args: Partial<StorageLocationListArgs> = {}) {
    const fixture = TestBed.createComponent(HostComponent);
    fixture.componentInstance.args.set({ ...listed, ...args });
    fixture.detectChanges();
    return { fixture, element: fixture.nativeElement as HTMLElement };
  }

  function text(element: Element | null | undefined): string | undefined {
    return element?.textContent?.replace(/\s+/g, ' ').trim();
  }

  function cards(element: HTMLElement): HTMLElement[] {
    return Array.from(element.querySelectorAll('.app-storage-location-card'));
  }

  function openMenu(element: HTMLElement, name: string, fixture: { detectChanges(): void }) {
    (element.querySelector(`[aria-label="Acciones de ${name}"]`) as HTMLButtonElement).click();
    fixture.detectChanges();
  }

  it('FR-ORG-002 shows each storage location as a card with its name and capacity', () => {
    const { element } = render();

    expect(element.querySelector('ul.app-storage-location-cards')).not.toBeNull();
    expect(
      cards(element).map((card) => [
        text(card.querySelector('.app-storage-location-name')),
        text(card.querySelector('.app-storage-location-capacity')),
      ]),
    ).toEqual([
      ['Congelador 1', 'Capacidad 1.500,25 kg'],
      ['Cámara', 'Capacidad 204 kg'],
    ]);
    const icon = cards(element)[0].querySelector('.app-storage-location-icon');
    expect(icon?.getAttribute('aria-hidden')).toBe('true');
    expect(icon?.querySelector('i.bi.bi-snow')).not.toBeNull();
  });

  it('FR-ORG-002 shows a bar of what is stored against the capacity, 0 until the inventory', () => {
    const [card] = cards(render().element);
    const bar = card.querySelector('[role="progressbar"]') as HTMLElement;

    expect(text(card.querySelector('.app-storage-location-used'))).toBe('0 kg de 1.500,25 kg');
    expect(text(card.querySelector('.app-storage-location-percent'))).toBe('0 %');
    expect(text(card.querySelector('.app-storage-location-room'))).toBe('Quedan 1.500,25 kg');
    expect(bar.getAttribute('aria-label')).toBe('Uso de Congelador 1');
    expect(bar.getAttribute('aria-valuenow')).toBe('0');
    expect(bar.getAttribute('aria-valuemin')).toBe('0');
    expect(bar.getAttribute('aria-valuemax')).toBe('100');
    expect(bar.getAttribute('aria-valuetext')).toBe('0 kg de 1.500,25 kg, 0 %');
    expect((bar.querySelector('.progress-bar') as HTMLElement).style.width).toBe('0%');
  });

  it.each([
    ['1200', 'bg-success', '1.200 kg de 1.500,25 kg', '80 %', 'Quedan 300,25 kg', 80],
    ['1300.5', 'bg-warning', '1.300,5 kg de 1.500,25 kg', '87 %', 'Quedan 199,75 kg', 87],
    [
      '1650.275',
      'bg-danger',
      '1.650,275 kg de 1.500,25 kg',
      '110 %',
      'Supera la capacidad en 150,025 kg',
      100,
    ],
  ])(
    'FR-ORG-002 with %s kg stored the bar is %s and says how much room is left',
    (...[stored, tone, used, percent, room, width]) => {
      const [card] = cards(render({ stored: { 'l-1': stored } }).element);
      const fill = card.querySelector('.progress-bar') as HTMLElement;

      expect(text(card.querySelector('.app-storage-location-used'))).toBe(used);
      expect(text(card.querySelector('.app-storage-location-percent'))).toBe(percent);
      expect(text(card.querySelector('.app-storage-location-room'))).toBe(room);
      expect(fill.classList).toContain(tone);
      expect(fill.style.width).toBe(`${width}%`);
      const over = tone === 'bg-danger';
      expect(
        card.querySelector('.app-storage-location-room')?.classList.contains('text-danger'),
      ).toBe(over);
      expect(
        card.querySelector('.app-storage-location-room .bi-exclamation-triangle') !== null,
      ).toBe(over);
    },
  );

  it('FR-ORG-002 says when the active site has no storage locations', () => {
    expect(text(render({ locations: [] }).element)).toBe(
      'Aún no hay almacenamientos en esta sede. Crea el primero con Nuevo almacenamiento.',
    );
  });

  it('FR-ORG-002 says that it is loading until the first list arrives', () => {
    expect(text(render({ locations: null, loading: true }).element)).toBe(
      'Cargando almacenamientos…',
    );
    expect(text(render({ locations: null, loading: false }).element)).toBe('');
  });

  it('FR-ORG-002 asks to edit a storage location from its menu of three dots', () => {
    const { fixture, element } = render();

    openMenu(element, 'Cámara', fixture);
    const edit = element.querySelector('#storage-location-actions-l-2 button') as HTMLButtonElement;
    expect(text(edit)).toBe('Editar');
    edit.click();

    expect(fixture.componentInstance.edited).toEqual(['l-2']);
  });

  it('FR-ORG-002 disables Edit while a change is on its way', () => {
    const { fixture, element } = render({ canEdit: false });

    openMenu(element, 'Cámara', fixture);

    expect(
      (element.querySelector('#storage-location-actions-l-2 button') as HTMLButtonElement).disabled,
    ).toBe(true);
  });
});
