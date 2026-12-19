import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of, Subject, throwError } from 'rxjs';
import { ApiError } from '../../../../shared/model/api-error.model';
import { ApiErrorCode } from '../../../../shared/model/api-error-code.model';
import { Site } from './model/site.model';
import { SiteStatus } from './model/site-status.model';
import { CreateSiteUseCase } from './use-cases/create-site/create-site.use-case';
import { ListSitesUseCase } from './use-cases/list-sites/list-sites.use-case';
import { RefreshVisibleSitesUseCase } from './use-cases/refresh-visible-sites/refresh-visible-sites.use-case';
import { RenameSiteUseCase } from './use-cases/rename-site/rename-site.use-case';
import { SitesPage } from './sites.page';

// FR-ORG-003: the page of the sites. It lists them, creates one with the form and renames one in
// its row. It checks the name while the user types and waits for the connection (NFR-UX-003);
// its presenter calls the use cases, which are simulated here.

const main = new Site('s-1', 'Sede principal', SiteStatus.ACTIVE, 0);
const north = new Site('s-2', 'Sede norte', SiteStatus.ACTIVE, 0);
const taken = 'Ya existe una sede con ese nombre. Escribe otro.';
const changed = 'Otra persona cambió estos datos. Vuelve a cargarlos e intenta de nuevo.';
const denied = 'No tienes permiso para esta acción.';

describe('FR-ORG-003 SitesPage', () => {
  let list: jest.Mock;
  let create: jest.Mock;
  let rename: jest.Mock;
  let online: jest.SpyInstance;
  let fixture: ComponentFixture<SitesPage>;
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
    return Array.from(element.querySelectorAll('app-site-list li')).map(
      (row) => row.querySelector('span')?.textContent?.trim() ?? '',
    );
  }

  function notice(): string | undefined {
    return element.querySelector('.app-sites-notice')?.textContent?.trim();
  }

  async function open(): Promise<void> {
    fixture = TestBed.createComponent(SitesPage);
    element = fixture.nativeElement as HTMLElement;
    fixture.detectChanges();
    await fixture.whenStable();
  }

  beforeEach(async () => {
    online = jest.spyOn(navigator, 'onLine', 'get').mockReturnValue(true);
    list = jest.fn().mockReturnValue(of([main]));
    create = jest.fn().mockReturnValue(of(north));
    rename = jest.fn();
    TestBed.configureTestingModule({
      providers: [
        { provide: ListSitesUseCase, useValue: { execute: list } },
        { provide: CreateSiteUseCase, useValue: { execute: create } },
        { provide: RenameSiteUseCase, useValue: { execute: rename } },
        { provide: RefreshVisibleSitesUseCase, useValue: { execute: () => of(undefined) } },
      ],
    });
    await open();
  });

  afterEach(() => jest.restoreAllMocks());

  it('FR-ORG-003 shows the title and the sites of the organization when it opens', () => {
    expect(element.querySelector('h2')?.textContent?.trim()).toBe('Sedes');
    expect(list).toHaveBeenCalledTimes(1);
    expect(names()).toEqual(['Sede principal']);
  });

  it('FR-ORG-003 says that it is loading until the first list arrives', async () => {
    const answer = new Subject<readonly Site[]>();
    list.mockReturnValue(answer);
    await open();

    expect(element.textContent).toContain('Cargando sedes…');
    answer.next([main]);
    fixture.detectChanges();
    expect(element.textContent).not.toContain('Cargando sedes…');
  });

  it('FR-ORG-003 shows why the list could not be read and lets the user try again', async () => {
    list.mockReturnValue(
      throwError(() => ApiError.fromProblem(ApiErrorCode.ACCESS_DENIED, denied)),
    );
    await open();

    expect(element.querySelector('[role="alert"]')?.textContent?.trim()).toBe(denied);
    list.mockReturnValue(of([main, north]));
    click('Intentar de nuevo');

    expect(element.querySelector('[role="alert"]')).toBeNull();
    expect(names()).toEqual(['Sede principal', 'Sede norte']);
  });

  describe('creating a site', () => {
    it('FR-ORG-003 allows Create only with a valid name and connection', () => {
      expect(button('Crear sede')?.disabled).toBe(true);

      type('new-site-name', '   ');
      expect(button('Crear sede')?.disabled).toBe(true);

      type('new-site-name', 'Sede norte');
      expect(button('Crear sede')?.disabled).toBe(false);
    });

    it('FR-ORG-003 says that the name is too long while the user types', () => {
      type('new-site-name', 'a'.repeat(101));

      expect(input('new-site-name').getAttribute('aria-invalid')).toBe('true');
      expect(element.querySelector('#new-site-name-error')?.textContent?.trim()).toBe(
        'Escribe el nombre de la sede, de hasta 100 caracteres.',
      );
      expect(button('Crear sede')?.disabled).toBe(true);
    });

    it('NFR-UX-003 cannot create without connection', () => {
      online.mockReturnValue(false);
      window.dispatchEvent(new Event('offline'));

      type('new-site-name', 'Sede norte');

      expect(button('Crear sede')?.disabled).toBe(true);
    });

    it('FR-ORG-003 creates the site, clears the name, says so and reads the list again', () => {
      type('new-site-name', ' Sede norte ');
      list.mockReturnValue(of([main, north]));

      submit('app-site-form form');

      expect(create).toHaveBeenCalledWith(' Sede norte ');
      expect(input('new-site-name').value).toBe('');
      expect(notice()).toBe('Se creó la sede Sede norte.');
      expect(names()).toEqual(['Sede principal', 'Sede norte']);
    });

    it('FR-ORG-003 shows that it is creating and does not send twice', () => {
      const answer = new Subject<Site>();
      create.mockReturnValue(answer);
      type('new-site-name', 'Sede norte');

      submit('app-site-form form');
      submit('app-site-form form');

      expect(create).toHaveBeenCalledTimes(1);
      expect(button('Creando…')?.getAttribute('aria-busy')).toBe('true');
      answer.next(north);
      fixture.detectChanges();
      expect(button('Crear sede')).toBeDefined();
    });

    it('FR-ORG-003 shows a name taken under the field, keeps it and forgets it when the user types', () => {
      create.mockReturnValue(
        throwError(() => ApiError.fromProblem(ApiErrorCode.SITE_NAME_TAKEN, taken)),
      );
      type('new-site-name', 'Sede principal');

      submit('app-site-form form');

      expect(input('new-site-name').value).toBe('Sede principal');
      expect(element.querySelector('#new-site-name-error')?.textContent?.trim()).toBe(taken);
      type('new-site-name', 'Sede principal 2');
      expect(element.querySelector('#new-site-name-error')).toBeNull();
    });

    it('FR-ORG-003 shows any other failure for the form and keeps the name', () => {
      create.mockReturnValue(throwError(() => ApiError.network()));
      type('new-site-name', 'Sede norte');

      submit('app-site-form form');

      expect(element.querySelector('app-site-form [role="alert"]')?.textContent?.trim()).toBe(
        ApiError.network().message,
      );
      expect(input('new-site-name').value).toBe('Sede norte');
      type('new-site-name', 'Sede norte 2');
      expect(element.querySelector('app-site-form [role="alert"]')).toBeNull();
    });
  });

  describe('renaming a site', () => {
    const renamed = new Site('s-1', 'Sede centro', SiteStatus.ACTIVE, 1);

    beforeEach(() => click('Editar Sede principal'));

    it('FR-ORG-003 opens the name in a field and allows Save only when it changed', () => {
      expect(input('site-name-s-1').value).toBe('Sede principal');
      expect(button('Guardar')?.disabled).toBe(true);

      type('site-name-s-1', ' Sede principal ');
      expect(button('Guardar')?.disabled).toBe(true);

      type('site-name-s-1', 'Sede centro');
      expect(button('Guardar')?.disabled).toBe(false);

      type('site-name-s-1', 'b'.repeat(101));
      expect(button('Guardar')?.disabled).toBe(true);
      expect(element.querySelector('#site-name-s-1-error')?.textContent?.trim()).toBe(
        'Escribe el nombre de la sede, de hasta 100 caracteres.',
      );
    });

    it('NFR-UX-003 cannot save without connection', () => {
      online.mockReturnValue(false);
      window.dispatchEvent(new Event('offline'));

      type('site-name-s-1', 'Sede centro');

      expect(button('Guardar')?.disabled).toBe(true);
    });

    it('FR-ORG-003 saves the new name, closes the edit, says so and reads the list again', () => {
      rename.mockReturnValue(of(renamed));
      list.mockReturnValue(of([renamed]));
      type('site-name-s-1', 'Sede centro');

      submit('app-site-list form');

      expect(rename).toHaveBeenCalledWith(main, 'Sede centro');
      expect(input('site-name-s-1')).toBeNull();
      expect(notice()).toBe('Se guardó la sede Sede centro.');
      expect(names()).toEqual(['Sede centro']);
    });

    it('FR-ORG-003 shows that it is saving, blocks the other edits and does not send twice', () => {
      const answer = new Subject<Site>();
      rename.mockReturnValue(answer);
      type('site-name-s-1', 'Sede centro');

      submit('app-site-list form');
      submit('app-site-list form');

      expect(rename).toHaveBeenCalledTimes(1);
      expect(button('Guardando…')?.getAttribute('aria-busy')).toBe('true');
      expect(button('Cancelar')?.disabled).toBe(true);
    });

    it('FR-ORG-003 shows a name taken under the field and keeps the edit open', () => {
      rename.mockReturnValue(
        throwError(() => ApiError.fromProblem(ApiErrorCode.SITE_NAME_TAKEN, taken)),
      );
      type('site-name-s-1', 'Sede norte');

      submit('app-site-list form');

      expect(input('site-name-s-1').value).toBe('Sede norte');
      expect(element.querySelector('#site-name-s-1-error')?.textContent?.trim()).toBe(taken);
      type('site-name-s-1', 'Sede norte 2');
      expect(element.querySelector('#site-name-s-1-error')).toBeNull();
    });

    it('FR-ORG-003 closes the edit when someone else changed the site and shows the new data', () => {
      rename.mockReturnValue(
        throwError(() => ApiError.fromProblem(ApiErrorCode.CONCURRENT_MODIFICATION, changed)),
      );
      list.mockReturnValue(of([new Site('s-1', 'Sede del centro', SiteStatus.ACTIVE, 1)]));
      type('site-name-s-1', 'Sede centro');

      submit('app-site-list form');

      expect(input('site-name-s-1')).toBeNull();
      expect(notice()).toBe(changed);
      expect(names()).toEqual(['Sede del centro']);
    });

    it('FR-ORG-003 shows any other failure in the edit and keeps it open', () => {
      rename.mockReturnValue(
        throwError(() => ApiError.fromProblem(ApiErrorCode.ACCESS_DENIED, denied)),
      );
      type('site-name-s-1', 'Sede centro');

      submit('app-site-list form');

      expect(element.querySelector('app-site-list [role="alert"]')?.textContent?.trim()).toBe(
        denied,
      );
      expect(input('site-name-s-1').value).toBe('Sede centro');
      type('site-name-s-1', 'Sede centro 2');
      expect(element.querySelector('app-site-list [role="alert"]')).toBeNull();
    });

    it('FR-ORG-003 cancels the edit without saving', () => {
      type('site-name-s-1', 'Sede centro');

      click('Cancelar');

      expect(input('site-name-s-1')).toBeNull();
      expect(names()).toEqual(['Sede principal']);
      expect(rename).not.toHaveBeenCalled();
    });

    it('FR-ORG-003 forgets the last notice when another action starts', () => {
      rename.mockReturnValue(of(renamed));
      type('site-name-s-1', 'Sede centro');
      submit('app-site-list form');
      expect(notice()).toBe('Se guardó la sede Sede centro.');

      click('Editar Sede principal');

      expect(notice()).toBeUndefined();
    });
  });
});
