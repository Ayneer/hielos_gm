import { formatNumber } from '@angular/common';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { LOCALE_ID, signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { throwError } from 'rxjs';
import { App } from './app';
import { appConfig } from './app.config';
import { routes } from './app.routes';
import { CurrentSessionService } from './core/session/current-session.service';
import { AuthLayout } from './layouts/auth/auth.layout';
import { MainLayout } from './layouts/main/main.layout';
import { ApiError } from './shared/model/api-error.model';
import { RoleAssignment } from './shared/model/role-assignment.model';
import { RoleScope } from './shared/model/role-scope.model';
import { UserSession } from './shared/model/user-session.model';
import { VisibleSite } from './shared/model/visible-site.model';

// FR-ACC-003: the session in force is simulated; without one, its check fails as the backend does.
const currentSession = {
  active: true,
  userName: signal('Ana Gómez'),
  session: signal<UserSession | null>(null),
  hasActiveSession: () => currentSession.active,
  knowsThereIsNoSession: () => false,
  restore: () => throwError(() => ApiError.fromProblem('SESSION_INVALID', 'Terminó.')),
  signInRedirect: () => TestBed.inject(Router).parseUrl('/auth/login'),
};

describe('NFR-FE-001 application startup', () => {
  beforeEach(async () => {
    currentSession.active = true;
    currentSession.session.set(null);
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [
        ...appConfig.providers,
        provideHttpClientTesting(),
        { provide: CurrentSessionService, useValue: currentSession },
      ],
    }).compileComponents();
  });

  it('NFR-FE-001 creates the root component', () => {
    const fixture = TestBed.createComponent(App);

    expect(fixture.componentInstance).toBeTruthy();
  });

  it('NFR-FE-001 renders the business name and a Spanish welcome text', async () => {
    const harness = await RouterTestingHarness.create('/');
    const element = harness.routeNativeElement as HTMLElement;

    expect(element.querySelector('h1')?.textContent?.trim()).toBe('Hielos G&M');
    expect(element.textContent).toContain('Sistema de pedidos, ventas e inventario');
  });

  it('NFR-FE-001 uses the Colombian Spanish locale', () => {
    expect(TestBed.inject(LOCALE_ID)).toBe('es-CO');
  });

  it('NFR-FE-001 formats numbers with the registered es-CO locale data', () => {
    expect(formatNumber(1234567.5, TestBed.inject(LOCALE_ID))).toBe('1.234.567,5');
  });

  it('NFR-FE-001 rejects a locale whose data was not registered', () => {
    expect(() => formatNumber(1, 'fr-CA')).toThrow(/Missing locale data/);
  });

  it('NFR-FE-001 keeps running when the URL does not match any route', async () => {
    const harness = await RouterTestingHarness.create();

    await harness.navigateByUrl('/route-that-does-not-exist');

    expect(TestBed.inject(Router).url).toBe('/');
  });

  it('NFR-UX-003 shows every page after signing in inside the main layout', async () => {
    const harness = await RouterTestingHarness.create('/');

    expect(routes).toContainEqual(expect.objectContaining({ path: '', component: MainLayout }));
    expect(harness.routeDebugElement?.componentInstance).toBeInstanceOf(MainLayout);
  });

  it('FR-ACC-003 opens the sign-in instead of the main layout without a session in force', async () => {
    currentSession.active = false;

    const harness = await RouterTestingHarness.create('/');

    expect(TestBed.inject(Router).url).toBe('/auth/login');
    expect(harness.routeDebugElement?.componentInstance).toBeInstanceOf(AuthLayout);
  });

  it('FR-ORG-003 loads the organization module lazily under /sites, inside the main layout', async () => {
    currentSession.session.set(
      new UserSession('u-2', 'Luis Pérez', 'luis@hielosgm.co', [], new Date()),
    );

    const harness = await RouterTestingHarness.create('/sites');

    // Without the role of the Administrator the guard of the module sends the user home.
    expect(TestBed.inject(Router).url).toBe('/');
    expect(harness.routeDebugElement?.componentInstance).toBeInstanceOf(MainLayout);
  });

  it('FR-ORG-003 opens the page of the sites for the Administrator of the organization', async () => {
    currentSession.session.set(
      new UserSession(
        'u-1',
        'Ana Gómez',
        'admin@hielosgm.co',
        [new RoleAssignment('ADMINISTRATOR', RoleScope.ORGANIZATION, null)],
        new Date(),
      ),
    );

    const harness = await RouterTestingHarness.create('/sites');

    expect(TestBed.inject(Router).url).toBe('/sites');
    expect(harness.routeNativeElement?.querySelector('h2')?.textContent?.trim()).toBe('Sedes');
    TestBed.inject(HttpTestingController).expectOne('/api/v1/sites').flush({ data: [] });
  });

  it('FR-ORG-002 opens the storage locations of the active site for the Administrator', async () => {
    sessionStorage.clear();
    currentSession.session.set(
      new UserSession(
        'u-1',
        'Ana Gómez',
        'admin@hielosgm.co',
        [new RoleAssignment('ADMINISTRATOR', RoleScope.ORGANIZATION, null)],
        new Date(),
        [new VisibleSite('s-1', 'Sede norte')],
      ),
    );

    const harness = await RouterTestingHarness.create('/storage-locations');
    TestBed.tick();

    expect(TestBed.inject(Router).url).toBe('/storage-locations');
    expect(harness.routeNativeElement?.querySelector('h2')?.textContent?.trim()).toBe(
      'Almacenamientos',
    );
    const request = TestBed.inject(HttpTestingController).expectOne('/api/v1/storage-locations');
    expect(request.request.headers.get('X-Site-Id')).toBe('s-1');
    request.flush({ data: [] });
  });

  it('FR-ORG-002 opens the main screen without loading the organization module', () => {
    const main = routes.find((route) => route.component === MainLayout);

    expect(main?.children?.[0]).toEqual({ path: '', pathMatch: 'full', children: [] });
    expect(main?.children?.[1]).toEqual(
      expect.objectContaining({ path: '', loadChildren: expect.any(Function) }),
    );
  });

  it('FR-ACC-002 shows the password screens inside the auth layout, loading the access module lazily', async () => {
    currentSession.active = false;
    const harness = await RouterTestingHarness.create('/auth/forgot-password');
    const element = harness.routeNativeElement as HTMLElement;

    expect(routes).toContainEqual(
      expect.objectContaining({
        path: 'auth',
        component: AuthLayout,
        loadChildren: expect.any(Function),
      }),
    );
    expect(harness.routeDebugElement?.componentInstance).toBeInstanceOf(AuthLayout);
    expect(element.querySelector('nav')).toBeNull();
    expect(element.querySelector('h2')?.textContent?.trim()).toBe('Recupera tu contraseña');
  });

  it('NFR-UX-003 leaves only the router outlet in the root component', async () => {
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    const element = fixture.nativeElement as HTMLElement;

    expect(Array.from(element.children).map((child) => child.tagName.toLowerCase())).toEqual([
      'router-outlet',
    ]);
  });
});
