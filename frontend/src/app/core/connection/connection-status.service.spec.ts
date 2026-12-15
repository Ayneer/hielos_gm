import { TestBed } from '@angular/core/testing';
import { ConnectionStatusService } from './connection-status.service';

// NFR-UX-003: the connection status follows the browser, so the layout can warn while there is
// no connection and a page can disable its Save button.
describe('NFR-UX-003 connection status', () => {
  afterEach(() => {
    jest.restoreAllMocks();
  });

  it('NFR-UX-003 starts online when the browser has a connection', () => {
    jest.spyOn(navigator, 'onLine', 'get').mockReturnValue(true);

    expect(TestBed.inject(ConnectionStatusService).online()).toBe(true);
  });

  it('NFR-UX-003 starts offline when the browser has no connection', () => {
    jest.spyOn(navigator, 'onLine', 'get').mockReturnValue(false);

    expect(TestBed.inject(ConnectionStatusService).online()).toBe(false);
  });

  it('NFR-UX-003 goes offline when the connection is lost and online when it comes back', () => {
    const service = TestBed.inject(ConnectionStatusService);

    window.dispatchEvent(new Event('offline'));
    expect(service.online()).toBe(false);

    window.dispatchEvent(new Event('online'));
    expect(service.online()).toBe(true);
  });

  it('NFR-UX-003 stops listening to the browser when the application is destroyed', () => {
    const service = TestBed.inject(ConnectionStatusService);

    TestBed.resetTestingModule();
    window.dispatchEvent(new Event('offline'));

    expect(service.online()).toBe(true);
  });

  it('NFR-UX-003 does not let other code change the status', () => {
    const online = TestBed.inject(ConnectionStatusService).online as unknown as {
      set?: unknown;
    };

    expect(online.set).toBeUndefined();
  });
});
