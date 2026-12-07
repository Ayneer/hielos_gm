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

    await new Promise((resolve) => setTimeout(resolve));
    expect(document.querySelector('app-root h1')?.textContent?.trim()).toBe('Hielos G&M');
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
