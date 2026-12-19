import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { BehaviorSubject, of, Subject, throwError } from 'rxjs';
import { ApiError } from '../../../../shared/model/api-error.model';
import { ApiErrorCode } from '../../../../shared/model/api-error-code.model';
import { VisibleSite } from '../../../../shared/model/visible-site.model';
import { InventoryUnit } from './model/inventory-unit.model';
import { StorageLocation } from './model/storage-location.model';
import { StorageLocationStatus } from './model/storage-location-status.model';
import { CreateStorageLocationUseCase } from './use-cases/create-storage-location/create-storage-location.use-case';
import { FollowActiveSiteUseCase } from './use-cases/follow-active-site/follow-active-site.use-case';
import { ListStorageLocationsUseCase } from './use-cases/list-storage-locations/list-storage-locations.use-case';
import { UpdateStorageLocationUseCase } from './use-cases/update-storage-location/update-storage-location.use-case';
import { StorageLocationsPage } from './storage-locations.page';

// FR-ORG-002: the page of the storage locations of the active site. It shows the site in which
// the user works and its storage locations; changing the site in the selector shows those of the
// new site and closes the forms, whose data belonged to the site before (ADR-011). It creates in a
// modal that opens with New storage location and ends with Cancel and Create (adjustment of the
// owner, 2026-12-19), and edits with the name and the capacity checked while the user types, and waits for the
// connection (NFR-UX-003); its presenter calls the use cases, which are simulated here.

const north = new VisibleSite('s-1', 'Sede norte');
const south = new VisibleSite('s-2', 'Sede sur');

function location(id: string, siteId: string, name: string, capacity: string, version = 0) {
  return new StorageLocation(
    id,
    siteId,
    name,
    InventoryUnit.KG,
    capacity,
    StorageLocationStatus.ACTIVE,
    version,
  );
}

const freezer = location('l-1', 's-1', 'Congelador 1', '204.500');
const coldRoom = location('l-2', 's-2', 'Cámara sur', '1500.000');
const tooLongName = 'Escribe el nombre del almacenamiento, de hasta 100 caracteres.';
const invalidCapacity = 'Escribe una capacidad mayor que 0, con hasta 3 decimales.';
const changed = 'Otra persona cambió estos datos. Vuelve a cargarlos e intenta de nuevo.';

describe('FR-ORG-002 StorageLocationsPage', () => {
  let activeSite: BehaviorSubject<VisibleSite | null>;
  let list: jest.Mock;
  let create: jest.Mock;
  let update: jest.Mock;
  let online: jest.SpyInstance;
  let fixture: ComponentFixture<StorageLocationsPage>;
  let element: HTMLElement;

  function input(id: string): HTMLInputElement {
    return element.querySelector(`#${id}`) as HTMLInputElement;
  }

  function button(name: string): HTMLButtonElement | undefined {
    return Array.from(element.querySelectorAll('button')).find(
      (candidate) =>
        (candidate.getAttribute('aria-label') ?? candidate.textContent?.trim()) === name,
    );
  }

  function type(id: string, text: string): void {
    input(id).value = text;
    input(id).dispatchEvent(new Event('input'));
    fixture.detectChanges();
  }

  function submit(selector: string): void {
    element.querySelector(selector)?.dispatchEvent(new Event('submit', { cancelable: true }));
    fixture.detectChanges();
  }

  function click(name: string): void {
    button(name)?.click();
    fixture.detectChanges();
  }

  function names(): string[] {
    return Array.from(
      element.querySelectorAll('app-storage-location-list .app-storage-location-name'),
    ).map((name) => name.textContent?.trim() ?? '');
  }

  function notice(): string | undefined {
    return element.querySelector('.app-storage-locations-notice')?.textContent?.trim();
  }

  function changeSite(site: VisibleSite | null): void {
    activeSite.next(site);
    fixture.detectChanges();
  }

  async function open(): Promise<void> {
    fixture = TestBed.createComponent(StorageLocationsPage);
    element = fixture.nativeElement as HTMLElement;
    fixture.detectChanges();
    await fixture.whenStable();
  }

  function dialog(): HTMLDialogElement | null {
    return element.querySelector('dialog#new-storage-location-modal');
  }

  function editDialog(): HTMLDialogElement | null {
    return element.querySelector('dialog#edit-storage-location-modal');
  }

  function openEdit(name: string): void {
    click(`Acciones de ${name}`);
    click('Editar');
  }

  function openNew(): void {
    click('Nuevo almacenamiento');
  }

  function fill(name: string, capacity: string): void {
    type('new-storage-location-name', name);
    type('new-storage-location-capacity', capacity);
  }

  beforeEach(async () => {
    // jsdom has the dialog element but not its methods; these follow what the browser does.
    HTMLDialogElement.prototype.showModal = function (this: HTMLDialogElement) {
      this.setAttribute('open', '');
    };
    HTMLDialogElement.prototype.close = function (this: HTMLDialogElement) {
      this.removeAttribute('open');
    };
    online = jest.spyOn(navigator, 'onLine', 'get').mockReturnValue(true);
    activeSite = new BehaviorSubject<VisibleSite | null>(north);
    list = jest.fn().mockReturnValue(of([freezer]));
    create = jest.fn().mockReturnValue(of(freezer));
    update = jest.fn().mockReturnValue(of(freezer));
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        {
          provide: FollowActiveSiteUseCase,
          useValue: { execute: () => activeSite, refresh: () => of(undefined) },
        },
        { provide: ListStorageLocationsUseCase, useValue: { execute: list } },
        { provide: CreateStorageLocationUseCase, useValue: { execute: create } },
        { provide: UpdateStorageLocationUseCase, useValue: { execute: update } },
      ],
    });
    await open();
  });

  afterEach(() => jest.restoreAllMocks());

  it('FR-ORG-002 shows the title, the active site and its storage locations when it opens', () => {
    expect(element.querySelector('h2')?.textContent?.trim()).toBe('Almacenamientos');
    expect(element.querySelector('.app-storage-locations-site')?.textContent?.trim()).toBe(
      'Sede activa: Sede norte',
    );
    expect(names()).toEqual(['Congelador 1']);
  });

  describe('FR-ORG-002 changing the active site', () => {
    it('FR-ORG-002 shows the storage locations of the new site', () => {
      list.mockReturnValue(of([coldRoom]));

      changeSite(south);

      expect(element.querySelector('.app-storage-locations-site')?.textContent?.trim()).toBe(
        'Sede activa: Sede sur',
      );
      expect(names()).toEqual(['Cámara sur']);
    });

    it('FR-ORG-002 shows no storage location of the site before while reading the new one', () => {
      list.mockReturnValue(new Subject());

      changeSite(south);

      expect(names()).toEqual([]);
      expect(element.textContent).toContain('Cargando almacenamientos…');
    });

    it('FR-ORG-002 closes the modal of the new storage location and clears it', () => {
      openNew();
      fill('Congelador 2', '0');
      expect(element.querySelector('#new-storage-location-capacity-error')).not.toBeNull();

      changeSite(south);

      expect(dialog()?.open).toBe(false);
      expect(input('new-storage-location-name')).toBeNull();
      openNew();
      expect(input('new-storage-location-name').value).toBe('');
      expect(input('new-storage-location-capacity').value).toBe('');
      expect(element.querySelector('#new-storage-location-capacity-error')).toBeNull();
    });

    it('FR-ORG-002 closes the edit and the notice of the site before', () => {
      openNew();
      fill('Congelador 2', '300');
      submit('app-storage-location-form form');
      openEdit('Congelador 1');
      expect(notice()).toBeUndefined();
      expect(input('storage-location-name-l-1')).not.toBeNull();

      changeSite(south);

      expect(input('storage-location-name-l-1')).toBeNull();
      expect(notice()).toBeUndefined();
    });

    it('FR-ORG-002 tells the user to create a site when there is none', () => {
      changeSite(null);

      const message = element.querySelector('.app-storage-locations-no-site');
      expect(message?.textContent?.replace(/\s+/g, ' ').trim()).toBe(
        'Aún no hay sedes. Crea una en Sedes para registrar sus almacenamientos.',
      );
      expect(message?.querySelector('a')?.getAttribute('href')).toBe('/sites');
      expect(button('Nuevo almacenamiento')).toBeUndefined();
      expect(element.querySelector('app-storage-location-form')).toBeNull();
      expect(element.querySelector('.app-storage-locations-site')).toBeNull();
    });
  });

  it('FR-ORG-002 shows why the list could not be read and lets the user try again', async () => {
    list.mockReturnValue(throwError(() => ApiError.network()));
    await open();

    expect(element.querySelector('[role="alert"]')?.textContent?.trim()).toBe(
      ApiError.network().message,
    );
    list.mockReturnValue(of([freezer]));
    click('Intentar de nuevo');

    expect(element.querySelector('[role="alert"]')).toBeNull();
    expect(names()).toEqual(['Congelador 1']);
  });

  it('FR-ORG-002 starts with the modal of the new storage location closed and empty', () => {
    expect(dialog()?.open).toBe(false);
    expect(element.querySelector('app-storage-location-form')).toBeNull();
  });

  describe('FR-ORG-002 creating a storage location', () => {
    beforeEach(() => openNew());

    it('FR-ORG-002 opens the form in a modal with New storage location and its plus icon', () => {
      const opener = button('Nuevo almacenamiento');
      expect(opener?.type).toBe('button');
      expect(opener?.querySelector('i.bi.bi-plus-lg')).not.toBeNull();
      expect(dialog()?.open).toBe(true);
      expect(dialog()?.querySelector('.modal-title')?.textContent?.trim()).toBe(
        'Nuevo almacenamiento',
      );
      expect(dialog()?.querySelector('#new-storage-location-name')).not.toBeNull();
    });

    it('FR-ORG-002 closes the modal with Cancel and forgets what was typed', () => {
      fill('Congelador 2', '300');

      click('Cancelar');

      expect(dialog()?.open).toBe(false);
      expect(create).not.toHaveBeenCalled();
      openNew();
      expect(input('new-storage-location-name').value).toBe('');
      expect(input('new-storage-location-capacity').value).toBe('');
    });

    it('FR-ORG-002 closes the modal with its X and with Escape', () => {
      click('Cerrar');
      expect(dialog()?.open).toBe(false);

      openNew();
      dialog()?.dispatchEvent(new Event('cancel', { cancelable: true }));
      fixture.detectChanges();

      expect(dialog()?.open).toBe(false);
    });

    it('FR-ORG-002 clears the notice when the modal opens', () => {
      fill('Congelador 2', '300');
      submit('app-storage-location-form form');
      expect(notice()).toBeDefined();

      openNew();

      expect(notice()).toBeUndefined();
    });

    it('FR-ORG-002 allows Create only with a valid name and capacity and connection', () => {
      expect(button('Crear')?.disabled).toBe(true);
      fill('Congelador 2', '');
      expect(button('Crear')?.disabled).toBe(true);
      fill('   ', '300');
      expect(button('Crear')?.disabled).toBe(true);

      fill('Congelador 2', '1.500,5');

      expect(button('Crear')?.disabled).toBe(false);
    });

    it('FR-ORG-002 says what is wrong with the name and the capacity while the user types', () => {
      fill('a'.repeat(101), '1,2345');

      expect(element.querySelector('#new-storage-location-name-error')?.textContent?.trim()).toBe(
        tooLongName,
      );
      expect(
        element.querySelector('#new-storage-location-capacity-error')?.textContent?.trim(),
      ).toBe(invalidCapacity);
      expect(button('Crear')?.disabled).toBe(true);
    });

    it('NFR-UX-003 cannot create without connection', () => {
      online.mockReturnValue(false);
      window.dispatchEvent(new Event('offline'));

      fill('Congelador 2', '300');

      expect(button('Crear')?.disabled).toBe(true);
    });

    it('FR-ORG-002 creates the storage location, closes the modal, says so and reads the list again', () => {
      const created = location('l-3', 's-1', 'Congelador 2', '1500.500');
      create.mockReturnValue(of(created));
      list.mockReturnValue(of([freezer, created]));
      fill(' Congelador 2 ', '1.500,5');

      submit('app-storage-location-form form');

      expect(create).toHaveBeenCalledWith(' Congelador 2 ', '1.500,5');
      expect(dialog()?.open).toBe(false);
      expect(input('new-storage-location-name')).toBeNull();
      expect(notice()).toBe('Se creó el almacenamiento Congelador 2 en Sede norte.');
      expect(names()).toEqual(['Congelador 1', 'Congelador 2']);
    });

    it('FR-ORG-002 says what was created without a site when the site left meanwhile', () => {
      const answer = new Subject<StorageLocation>();
      create.mockReturnValue(answer);
      fill('Congelador 2', '300');
      submit('app-storage-location-form form');

      changeSite(null);
      answer.next(location('l-3', 's-1', 'Congelador 2', '300.000'));
      fixture.detectChanges();

      expect(notice()).toBe('Se creó el almacenamiento Congelador 2.');
    });

    it('FR-ORG-002 sends nothing when the form is not valid', () => {
      fill('Congelador 2', '0');

      submit('app-storage-location-form form');

      expect(create).not.toHaveBeenCalled();
    });

    it('FR-ORG-002 shows that it is creating and does not send twice', () => {
      const answer = new Subject<StorageLocation>();
      create.mockReturnValue(answer);
      fill('Congelador 2', '300');

      submit('app-storage-location-form form');
      submit('app-storage-location-form form');

      expect(create).toHaveBeenCalledTimes(1);
      expect(button('Creando…')?.getAttribute('aria-busy')).toBe('true');
    });

    it.each([
      [ApiErrorCode.STORAGE_LOCATION_NAME_INVALID, 'new-storage-location-name-error'],
      [ApiErrorCode.STORAGE_CAPACITY_INVALID, 'new-storage-location-capacity-error'],
    ])('FR-ORG-002 shows %s under its field until the user types', (...[code, errorId]) => {
      create.mockReturnValue(throwError(() => ApiError.fromProblem(code, 'Mensaje del backend.')));
      fill('Congelador 2', '300');

      submit('app-storage-location-form form');

      expect(element.querySelector(`#${errorId}`)?.textContent?.trim()).toBe(
        'Mensaje del backend.',
      );
      expect(input('new-storage-location-name').value).toBe('Congelador 2');
      fill('Congelador 3', '301');
      expect(element.querySelector(`#${errorId}`)).toBeNull();
    });

    it('FR-ORG-002 shows any other failure for the form and keeps the data', () => {
      create.mockReturnValue(throwError(() => ApiError.network()));
      fill('Congelador 2', '300');

      submit('app-storage-location-form form');

      expect(
        element.querySelector('app-storage-location-form [role="alert"]')?.textContent?.trim(),
      ).toBe(ApiError.network().message);
      expect(input('new-storage-location-capacity').value).toBe('300');
    });
  });

  describe('FR-ORG-002 editing a storage location', () => {
    beforeEach(() => openEdit('Congelador 1'));

    it('FR-ORG-002 opens the edit in a modal with the name and the capacity in Colombian format', () => {
      expect(editDialog()?.open).toBe(true);
      expect(editDialog()?.querySelector('.modal-title')?.textContent?.trim()).toBe(
        'Editar almacenamiento',
      );
      expect(input('storage-location-name-l-1').value).toBe('Congelador 1');
      expect(input('storage-location-capacity-l-1').value).toBe('204,5');
      expect(button('Guardar')?.disabled).toBe(true);
    });

    it('FR-ORG-002 allows Save only when something changed and is valid', () => {
      type('storage-location-capacity-l-1', '204,500');
      expect(button('Guardar')?.disabled).toBe(true);

      type('storage-location-capacity-l-1', '300');
      expect(button('Guardar')?.disabled).toBe(false);

      type('storage-location-capacity-l-1', '0');
      expect(button('Guardar')?.disabled).toBe(true);
      expect(
        element.querySelector('#storage-location-capacity-l-1-error')?.textContent?.trim(),
      ).toBe(invalidCapacity);

      type('storage-location-capacity-l-1', '204,5');
      type('storage-location-name-l-1', 'Congelador A');
      expect(button('Guardar')?.disabled).toBe(false);

      type('storage-location-name-l-1', 'a'.repeat(101));
      expect(element.querySelector('#storage-location-name-l-1-error')?.textContent?.trim()).toBe(
        tooLongName,
      );
      expect(button('Guardar')?.disabled).toBe(true);
    });

    it('FR-ORG-002 saves the change, closes the edit and says so', () => {
      const saved = location('l-1', 's-1', 'Congelador A', '300.000', 1);
      update.mockReturnValue(of(saved));
      list.mockReturnValue(of([saved]));
      type('storage-location-name-l-1', 'Congelador A');
      type('storage-location-capacity-l-1', '300');

      submit('app-storage-location-edit-form form');

      expect(update).toHaveBeenCalledWith(freezer, 'Congelador A', '300');
      expect(input('storage-location-name-l-1')).toBeNull();
      expect(notice()).toBe('Se guardó el almacenamiento Congelador A.');
      expect(names()).toEqual(['Congelador A']);
    });

    it('FR-ORG-002 sends nothing when nothing changed', () => {
      submit('app-storage-location-edit-form form');

      expect(update).not.toHaveBeenCalled();
    });

    it('FR-ORG-002 does not open another edit while saving', () => {
      update.mockReturnValue(new Subject());
      type('storage-location-capacity-l-1', '300');

      submit('app-storage-location-edit-form form');

      expect(button('Guardando…')?.getAttribute('aria-busy')).toBe('true');
      expect(button('Cancelar')?.disabled).toBe(true);
    });

    it('FR-ORG-002 closes the edit with Cancel', () => {
      click('Cancelar');

      expect(editDialog()?.open).toBe(false);
      expect(input('storage-location-name-l-1')).toBeNull();
    });

    it('FR-ORG-002 closes the edit with its X and with Escape, but not while saving', () => {
      (editDialog()?.querySelector('button.btn-close') as HTMLButtonElement).click();
      fixture.detectChanges();
      expect(editDialog()?.open).toBe(false);

      openEdit('Congelador 1');
      update.mockReturnValue(new Subject());
      type('storage-location-capacity-l-1', '300');
      submit('app-storage-location-edit-form form');
      editDialog()?.dispatchEvent(new Event('cancel', { cancelable: true }));
      fixture.detectChanges();
      expect(editDialog()?.open).toBe(true);
    });

    it('FR-ORG-002 shows the cards with the bar of what is stored, 0 until the inventory', () => {
      expect(element.querySelector('.app-storage-location-used')?.textContent?.trim()).toBe(
        '0 kg de 204,5 kg',
      );
    });

    it.each([
      [ApiErrorCode.STORAGE_LOCATION_NAME_INVALID, 'storage-location-name-l-1-error'],
      [ApiErrorCode.STORAGE_CAPACITY_INVALID, 'storage-location-capacity-l-1-error'],
    ])('FR-ORG-002 shows %s under its field until the user types', (...[code, errorId]) => {
      update.mockReturnValue(throwError(() => ApiError.fromProblem(code, 'Mensaje del backend.')));
      type('storage-location-capacity-l-1', '300');

      submit('app-storage-location-edit-form form');

      expect(element.querySelector(`#${errorId}`)?.textContent?.trim()).toBe(
        'Mensaje del backend.',
      );
      type('storage-location-name-l-1', 'Congelador B');
      type('storage-location-capacity-l-1', '301');
      expect(element.querySelector(`#${errorId}`)).toBeNull();
    });

    it('FR-ORG-002 closes the edit and warns when someone else changed the storage location', () => {
      update.mockReturnValue(
        throwError(() => ApiError.fromProblem(ApiErrorCode.CONCURRENT_MODIFICATION, changed)),
      );
      type('storage-location-capacity-l-1', '300');

      submit('app-storage-location-edit-form form');

      expect(input('storage-location-name-l-1')).toBeNull();
      expect(notice()).toBe(changed);
    });

    it('FR-ORG-002 keeps the edit open and shows any other failure', () => {
      update.mockReturnValue(throwError(() => ApiError.network()));
      type('storage-location-capacity-l-1', '300');

      submit('app-storage-location-edit-form form');

      expect(
        element.querySelector('app-storage-location-edit-form [role="alert"]')?.textContent?.trim(),
      ).toBe(ApiError.network().message);
      expect(input('storage-location-capacity-l-1').value).toBe('300');
    });
  });
});
