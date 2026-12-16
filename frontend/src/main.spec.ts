import { environment } from './app/core/config/environments/environment';

describe('NFR-TST-002 application entry point', () => {
  afterEach(() => {
    document.body.innerHTML = '';
    jest.restoreAllMocks();
  });

  it('NFR-TST-002 boots the application from main.ts', async () => {
    document.body.innerHTML = '<app-root></app-root>';

    await jest.isolateModulesAsync(async () => {
      await import('./main');
    });

    // The business name comes from the environment, bound once the first navigation renders.
    const title = (): string | undefined =>
      document.querySelector('app-root h1')?.textContent?.trim();
    for (let tick = 0; tick < 50 && !title(); tick++) {
      await new Promise((resolve) => setTimeout(resolve, 10));
    }
    expect(title()).toBe(environment.businessName);
  });

  it('NFR-TST-002 reports a failed start on the console', async () => {
    const failure = new Error('bootstrap failed');
    const consoleError = jest.spyOn(console, 'error').mockImplementation(() => undefined);

    await jest.isolateModulesAsync(async () => {
      jest.doMock('@angular/platform-browser', () => ({
        bootstrapApplication: () => Promise.reject(failure),
      }));
      await import('./main');
    });

    await new Promise((resolve) => setTimeout(resolve));
    expect(consoleError).toHaveBeenCalledWith(failure);
  });
});
