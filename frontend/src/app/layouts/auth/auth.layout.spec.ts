import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { APP_ENVIRONMENT } from '../../core/config/app-environment';
import { ConnectionStatusService } from '../../core/connection/connection-status.service';
import { AuthLayout } from './auth.layout';

// FR-ACC-002 and NFR-UX-003: the frame of the screens without a session (create, reset or recover
// the password): the business name, the strip without connection and the content of the route,
// without the main menu.

describe('FR-ACC-002 auth layout', () => {
  let fixture: ComponentFixture<AuthLayout>;
  let element: HTMLElement;

  function status(): HTMLElement {
    return element.querySelector('[role="status"]') as HTMLElement;
  }

  beforeEach(async () => {
    jest.spyOn(navigator, 'onLine', 'get').mockReturnValue(true);
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        { provide: APP_ENVIRONMENT, useValue: { name: 'dev', businessName: 'Hielos Prueba' } },
      ],
    });
    fixture = TestBed.createComponent(AuthLayout);
    element = fixture.nativeElement as HTMLElement;
    await fixture.whenStable();
  });

  afterEach(() => jest.restoreAllMocks());

  it('FR-ACC-002 shows the business name of the environment and the content of the route, without the menu', () => {
    expect(element.querySelector('header h1')?.textContent?.trim()).toBe('Hielos Prueba');
    expect(element.querySelector('main router-outlet')).not.toBeNull();
    expect(element.querySelector('nav')).toBeNull();
  });

  it('NFR-UX-003 warns while there is no connection', async () => {
    expect(status().querySelector('app-offline-notice')).toBeNull();

    window.dispatchEvent(new Event('offline'));
    await fixture.whenStable();
    expect(status().textContent).toContain('Sin conexión a internet.');

    window.dispatchEvent(new Event('online'));
    await fixture.whenStable();
    expect(status().querySelector('app-offline-notice')).toBeNull();
    expect(TestBed.inject(ConnectionStatusService).online()).toBe(true);
  });
});
