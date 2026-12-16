import { formatNumber } from '@angular/common';
import { LOCALE_ID } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { App } from './app';
import { appConfig } from './app.config';
import { routes } from './app.routes';
import { AuthLayout } from './layouts/auth/auth.layout';
import { MainLayout } from './layouts/main/main.layout';

describe('NFR-FE-001 application startup', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: appConfig.providers,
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

  it('FR-ACC-002 shows the password screens inside the auth layout, loading the access module lazily', async () => {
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
