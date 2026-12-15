import { readFileSync } from 'node:fs';
import { join } from 'node:path';

// NFR-UX-003: the MVP needs a connection (SPEC). There is no offline mode: no service worker, no
// web manifest and nothing kept in the browser to send later (the storage itself is checked by
// NFR-SEC-001). The page fits the width of a phone.

const projectRoot = join(__dirname, '..', '..', '..');

function read(path: string): string {
  return readFileSync(join(projectRoot, path), 'utf8');
}

describe('NFR-UX-003 online only and sized for phones', () => {
  it('NFR-UX-003 does not install the Angular service worker', () => {
    const manifest = JSON.parse(read('package.json')) as Record<string, Record<string, string>>;
    const packages = Object.keys({ ...manifest['dependencies'], ...manifest['devDependencies'] });

    expect(packages).not.toContain('@angular/service-worker');
  });

  it('NFR-UX-003 does not build a service worker or a web manifest', () => {
    const workspace = read('angular.json');

    for (const setting of ['serviceWorker', 'ngsw-config', 'manifest.webmanifest']) {
      expect(workspace).not.toContain(setting);
    }
    expect(read('src/index.html')).not.toMatch(/rel="manifest"/);
  });

  it('NFR-UX-003 never registers a service worker in the application', () => {
    expect(read('src/main.ts')).not.toMatch(/serviceWorker|provideServiceWorker/);
    expect(read('src/app/app.config.ts')).not.toMatch(/serviceWorker|provideServiceWorker/);
  });

  it('NFR-UX-003 sizes the page to the width of the device', () => {
    expect(read('src/index.html')).toContain(
      '<meta name="viewport" content="width=device-width, initial-scale=1">',
    );
  });
});
