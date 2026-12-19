import { signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Observable, Subject } from 'rxjs';
import { APP_ENVIRONMENT } from '../../core/config/app-environment';
import { ActiveSiteService } from '../../core/session/active-site.service';
import { CurrentSessionService } from '../../core/session/current-session.service';
import { ApiError } from '../../shared/model/api-error.model';
import { RoleAssignment } from '../../shared/model/role-assignment.model';
import { RoleScope } from '../../shared/model/role-scope.model';
import { UserSession } from '../../shared/model/user-session.model';
import { VisibleSite } from '../../shared/model/visible-site.model';
import { MainLayout } from './main.layout';

// FR-ACC-003: the session in force; signing out answers through a subject the test controls.
class FakeCurrentSession {
  readonly userName = signal('Ana Gómez');
  readonly session = signal<UserSession | null>(null);
  answer = new Subject<void>();
  readonly signOut = jest.fn((): Observable<void> => this.answer);
}

// NFR-UX-003: the main layout opens and closes its menu with a hamburger button on any screen and
// warns while there is no connection. The size and look of each layout are checked in the
// browser (e2e/mobile-online.e2e.ts).
describe('NFR-UX-003 main layout', () => {
  let fixture: ComponentFixture<MainLayout>;
  let element: HTMLElement;
  let currentSession: FakeCurrentSession;

  async function render(): Promise<void> {
    fixture = TestBed.createComponent(MainLayout);
    element = fixture.nativeElement as HTMLElement;
    await fixture.whenStable();
  }

  /** Emulates the width of the screen: wide is a computer, from 768 px. */
  function screen(wide: boolean): void {
    jest
      .spyOn(window, 'matchMedia')
      .mockImplementation(
        (query) => ({ matches: query === '(min-width: 768px)' && wide }) as MediaQueryList,
      );
  }

  function menuButton(): HTMLButtonElement {
    return element.querySelector('button[aria-controls="main-menu"]') as HTMLButtonElement;
  }

  function menu(): HTMLElement {
    return element.querySelector('#main-menu') as HTMLElement;
  }

  function menuIsOpen(): boolean {
    return menu().classList.contains('app-menu-open');
  }

  function status(): HTMLElement {
    return element.querySelector('[role="status"]') as HTMLElement;
  }

  async function click(target: HTMLElement | null | undefined): Promise<void> {
    target?.click();
    await fixture.whenStable();
  }

  beforeEach(async () => {
    jest.spyOn(navigator, 'onLine', 'get').mockReturnValue(true);
    screen(false);
    currentSession = new FakeCurrentSession();
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        { provide: APP_ENVIRONMENT, useValue: { name: 'dev', businessName: 'Hielos Prueba' } },
        { provide: CurrentSessionService, useValue: currentSession },
      ],
    });
    await render();
  });

  afterEach(() => {
    jest.restoreAllMocks();
  });

  it('NFR-UX-003 shows the business name of the environment, the main menu and the content of the route', () => {
    expect(element.querySelector('header h1')?.textContent?.trim()).toBe('Hielos Prueba');
    expect(menu().getAttribute('aria-label')).toBe('Menú principal');
    expect(element.querySelector('main router-outlet')).not.toBeNull();
    expect(element.querySelector('main')?.textContent).toContain(
      'Sistema de pedidos, ventas e inventario',
    );
  });

  it('NFR-UX-003 lists the start page in the menu', () => {
    const links = Array.from(menu().querySelectorAll('a'));

    expect(links.map((link) => link.textContent?.trim())).toEqual(['Inicio']);
    expect(links[0].getAttribute('href')).toBe('/');
  });

  it('NFR-UX-003 shows an icon and a label for each option of the menu', () => {
    const links = Array.from(menu().querySelectorAll('a'));

    expect(links.length).toBeGreaterThan(0);
    for (const link of links) {
      expect(link.querySelector('svg[aria-hidden="true"]')).not.toBeNull();
      expect(link.querySelector('.app-menu-label')?.textContent?.trim()).not.toBe('');
    }
  });

  it('NFR-UX-003 names each option with a tooltip only while the menu shows icons alone', async () => {
    const link = (): HTMLAnchorElement => menu().querySelector('a') as HTMLAnchorElement;

    expect(link().getAttribute('title')).toBe('Inicio');

    await click(menuButton());

    expect(link().hasAttribute('title')).toBe(false);
  });

  it('NFR-UX-003 shows the menu button as a hamburger icon with a Spanish name', () => {
    expect(menuButton().querySelector('svg')).not.toBeNull();
    expect(menuButton().textContent?.trim()).toBe('');
    expect(menuButton().getAttribute('aria-label')).toBe('Abrir menú');
  });

  it('NFR-UX-003 starts with the menu closed on a phone', () => {
    expect(menuButton().getAttribute('aria-expanded')).toBe('false');
    expect(menuIsOpen()).toBe(false);
  });

  it('NFR-UX-003 starts with the menu open on a computer', async () => {
    screen(true);
    await render();

    expect(menuButton().getAttribute('aria-expanded')).toBe('true');
    expect(menuButton().getAttribute('aria-label')).toBe('Cerrar menú');
    expect(menuIsOpen()).toBe(true);
  });

  it('NFR-UX-003 opens and closes the menu with the hamburger button', async () => {
    await click(menuButton());

    expect(menuButton().getAttribute('aria-expanded')).toBe('true');
    expect(menuButton().getAttribute('aria-label')).toBe('Cerrar menú');
    expect(menuIsOpen()).toBe(true);

    await click(menuButton());

    expect(menuButton().getAttribute('aria-expanded')).toBe('false');
    expect(menuButton().getAttribute('aria-label')).toBe('Abrir menú');
    expect(menuIsOpen()).toBe(false);
  });

  it('NFR-UX-003 closes the menu after choosing an option on a phone', async () => {
    await click(menuButton());

    await click(menu().querySelector('a'));

    expect(menuIsOpen()).toBe(false);
  });

  it('NFR-UX-003 keeps the menu open after choosing an option on a computer', async () => {
    screen(true);
    await render();

    await click(menu().querySelector('a'));

    expect(menuIsOpen()).toBe(true);
  });

  it('NFR-UX-003 shows no notice while there is a connection', () => {
    expect(status()).not.toBeNull();
    expect(status().querySelector('app-offline-notice')).toBeNull();
  });

  it('NFR-UX-003 warns while there is no connection and stops when it comes back', async () => {
    window.dispatchEvent(new Event('offline'));
    await fixture.whenStable();

    expect(status().textContent).toContain('Sin conexión a internet');

    window.dispatchEvent(new Event('online'));
    await fixture.whenStable();

    expect(status().querySelector('app-offline-notice')).toBeNull();
  });

  it('NFR-UX-003 warns from the start when the page opens without connection', async () => {
    jest.spyOn(navigator, 'onLine', 'get').mockReturnValue(false);
    TestBed.resetTestingModule();
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        { provide: APP_ENVIRONMENT, useValue: { name: 'dev', businessName: 'Hielos Prueba' } },
      ],
    });

    await render();

    expect(status().textContent).toContain('Sin conexión a internet');
  });

  // FR-ORG-003: only the Administrator of the organization manages sites, so the option is hidden
  // from anyone else, and so are the storage locations of the active site (FR-ORG-002). The session
  // in memory decides; it changes without opening the layout again.
  describe('FR-ORG-003 options by role', () => {
    function sessionWith(...roles: RoleAssignment[]): UserSession {
      return new UserSession('u-1', 'Ana Gómez', 'admin@hielosgm.co', roles, new Date());
    }

    function labels(): (string | undefined)[] {
      return Array.from(menu().querySelectorAll('a')).map((link) => link.textContent?.trim());
    }

    it('FR-ORG-003 shows Sedes to the Administrator of the organization', async () => {
      currentSession.session.set(
        sessionWith(new RoleAssignment('ADMINISTRATOR', RoleScope.ORGANIZATION, null)),
      );
      await fixture.whenStable();

      expect(labels()).toEqual(['Inicio', 'Sedes', 'Almacenamientos']);
      expect(menu().querySelectorAll('a')[1].getAttribute('href')).toBe('/sites');
      expect(menu().querySelectorAll('a')[2].getAttribute('href')).toBe('/storage-locations');
    });

    it.each([
      ['a role of one site', [new RoleAssignment('SELLER', RoleScope.SITE, 's-1')]],
      ['no roles', []],
    ])('FR-ORG-003 hides Sedes from a user with %s', async (...[, roles]) => {
      currentSession.session.set(sessionWith(...roles));
      await fixture.whenStable();

      expect(labels()).toEqual(['Inicio']);
    });

    it('FR-ORG-003 hides Sedes when the session is forgotten', async () => {
      currentSession.session.set(
        sessionWith(new RoleAssignment('ADMINISTRATOR', RoleScope.ORGANIZATION, null)),
      );
      await fixture.whenStable();
      currentSession.session.set(null);
      await fixture.whenStable();

      expect(labels()).toEqual(['Inicio']);
    });
  });

  // FR-ORG-002: the selector of the active site, always visible in the header (ADR-011). It lists
  // the sites of the session; choosing one makes it the active site of the tab. It waits while a
  // change on a site or the sign-out is on its way.
  describe('FR-ORG-002 selector of the active site', () => {
    const north = new VisibleSite('s-1', 'Sede norte');
    const south = new VisibleSite('s-2', 'Sede sur');

    function selector(): HTMLSelectElement {
      return element.querySelector('header select#active-site') as HTMLSelectElement;
    }

    function options(): (string | undefined)[] {
      return Array.from(selector().options).map((option) => option.textContent?.trim());
    }

    async function signIn(...sites: VisibleSite[]): Promise<void> {
      currentSession.session.set(
        new UserSession('u-1', 'Ana Gómez', 'admin@hielosgm.co', [], new Date(), sites),
      );
      await fixture.whenStable();
    }

    beforeEach(() => sessionStorage.clear());

    afterEach(() => sessionStorage.clear());

    it('FR-ORG-002 shows the sites of the session with a Spanish name', async () => {
      await signIn(north, south);

      expect(element.querySelector('label[for="active-site"]')?.textContent?.trim()).toBe(
        'Sede activa',
      );
      expect(options()).toEqual(['Sede norte', 'Sede sur']);
      expect(selector().value).toBe('s-1');
      expect(selector().disabled).toBe(false);
    });

    it('FR-ORG-002 stays visible with a single site', async () => {
      await signIn(south);

      expect(options()).toEqual(['Sede sur']);
      expect(selector().value).toBe('s-2');
    });

    it('FR-ORG-002 says that there are no sites when the user sees none', async () => {
      await signIn();

      expect(options()).toEqual(['Sin sedes']);
      expect(selector().disabled).toBe(true);
    });

    it('FR-ORG-002 changes the active site of the tab', async () => {
      await signIn(north, south);

      selector().value = 's-2';
      selector().dispatchEvent(new Event('change'));
      await fixture.whenStable();

      expect(TestBed.inject(ActiveSiteService).activeSite()).toBe(south);
      expect(selector().value).toBe('s-2');
    });

    it('FR-ORG-002 waits while a change on a site is on its way', async () => {
      await signIn(north, south);
      const end = TestBed.inject(ActiveSiteService).startSiteWrite();
      await fixture.whenStable();

      expect(selector().disabled).toBe(true);
      end();
      await fixture.whenStable();
      expect(selector().disabled).toBe(false);
    });

    it('FR-ORG-002 waits while the session is being closed', async () => {
      await signIn(north, south);

      await click(element.querySelector('button[aria-label="Cerrar sesión"]') as HTMLElement);

      expect(selector().disabled).toBe(true);
    });
  });

  describe('FR-ACC-003 signing out from the header', () => {
    function signOutButton(): HTMLButtonElement {
      return element.querySelector('button[aria-label="Cerrar sesión"]') as HTMLButtonElement;
    }

    function alert(): HTMLElement | null {
      return element.querySelector('[role="alert"]');
    }

    it('FR-ACC-003 shows the name of the user who signed in', () => {
      expect(element.querySelector('header .app-user')?.textContent?.trim()).toBe('Ana Gómez');
    });

    it('FR-ACC-003 closes the session with the Cerrar sesión button', async () => {
      expect(signOutButton().textContent?.trim()).toBe('Cerrar sesión');

      await click(signOutButton());

      expect(currentSession.signOut).toHaveBeenCalledTimes(1);
      expect(signOutButton().disabled).toBe(true);
      expect(signOutButton().getAttribute('aria-busy')).toBe('true');
      currentSession.answer.next();
      currentSession.answer.complete();
      await fixture.whenStable();
      // The layout is about to close: the button stays busy until the sign-in opens.
      expect(signOutButton().disabled).toBe(true);
    });

    it('FR-ACC-003 covers the whole screen and blocks every other control while signing out', async () => {
      const overlay = () => element.querySelector('app-loading-overlay');
      const blocked = () =>
        Array.from(element.querySelectorAll('.app-connection, header, .app-body')).map((part) =>
          part.hasAttribute('inert'),
        );
      expect(overlay()).toBeNull();
      expect(blocked()).toEqual([false, false, false]);

      await click(signOutButton());

      expect(overlay()?.textContent?.trim()).toBe('Cerrando sesión…');
      expect(blocked()).toEqual([true, true, true]);
      const openBefore = menuIsOpen();
      fixture.componentInstance['toggleMenu']();
      fixture.componentInstance['optionChosen']();
      await fixture.whenStable();
      expect(menuIsOpen()).toBe(openBefore);
    });

    it('FR-ACC-003 frees the screen again when the session could not be closed', async () => {
      await click(signOutButton());
      currentSession.answer.error(ApiError.network());
      await fixture.whenStable();

      expect(element.querySelector('app-loading-overlay')).toBeNull();
      expect(element.querySelector('header')?.hasAttribute('inert')).toBe(false);
      await click(menuButton());
      expect(menuIsOpen()).toBe(true);
    });

    it('FR-ACC-003 does not close the session twice while the first attempt is on its way', async () => {
      await click(signOutButton());
      fixture.componentInstance['signOut']();

      expect(currentSession.signOut).toHaveBeenCalledTimes(1);
    });

    it('FR-ACC-003 keeps the session and shows why when it could not be closed', async () => {
      await click(signOutButton());
      currentSession.answer.error(ApiError.network());
      await fixture.whenStable();

      expect(alert()?.textContent?.trim()).toBe(ApiError.network().message);
      expect(signOutButton().disabled).toBe(false);

      currentSession.answer = new Subject<void>();
      await click(signOutButton());
      expect(alert()).toBeNull();
    });

    it('FR-ACC-003 shows the generic message when the failure is not an answer of the API', async () => {
      await click(signOutButton());
      currentSession.answer.error(new Error('fallo inesperado'));
      await fixture.whenStable();

      expect(alert()?.textContent?.trim()).toBe(ApiError.unknown().message);
    });

    it('FR-ACC-003 cannot close the session without connection', async () => {
      jest.spyOn(navigator, 'onLine', 'get').mockReturnValue(false);
      window.dispatchEvent(new Event('offline'));
      await fixture.whenStable();

      expect(signOutButton().disabled).toBe(true);
      fixture.componentInstance['signOut']();
      expect(currentSession.signOut).not.toHaveBeenCalled();
    });
  });
});
