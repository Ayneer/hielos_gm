import { readFileSync } from 'node:fs';
import { join } from 'node:path';
import { TestBed } from '@angular/core/testing';
import { APP_ENVIRONMENT, AppEnvironment } from './app-environment';
import { environment as pdn } from './environments/environment.pdn';
import { environment as qa } from './environments/environment.qa';

// FR-ACC-002: values that change by environment, such as the business name that the screens show,
// come from one file per environment, chosen when building (ADR-001, section 2).

interface AngularJson {
  projects: {
    frontend: {
      architect: {
        build: {
          configurations: Record<
            string,
            { fileReplacements?: { replace: string; with: string }[] }
          >;
        };
      };
    };
  };
}

const projectRoot = join(__dirname, '..', '..', '..', '..');
const folder = 'src/app/core/config/environments';

function replacementsOf(configuration: string) {
  const angularJson = JSON.parse(
    readFileSync(join(projectRoot, 'angular.json'), 'utf8'),
  ) as AngularJson;
  return angularJson.projects.frontend.architect.build.configurations[configuration]
    .fileReplacements;
}

describe('FR-ACC-002 APP_ENVIRONMENT', () => {
  it('FR-ACC-002 gives the values of the development environment by default', () => {
    expect(TestBed.inject(APP_ENVIRONMENT)).toEqual<AppEnvironment>({
      name: 'dev',
      businessName: 'Hielos G&M',
    });
  });

  it('FR-ACC-002 has a file for qa and for pdn with the business name', () => {
    expect(qa).toEqual<AppEnvironment>({ name: 'qa', businessName: 'Hielos G&M' });
    expect(pdn).toEqual<AppEnvironment>({ name: 'pdn', businessName: 'Hielos G&M' });
  });

  it('FR-ACC-002 replaces the file when building for qa or for production (pdn)', () => {
    expect(replacementsOf('qa')).toEqual([
      { replace: `${folder}/environment.ts`, with: `${folder}/environment.qa.ts` },
    ]);
    expect(replacementsOf('production')).toEqual([
      { replace: `${folder}/environment.ts`, with: `${folder}/environment.pdn.ts` },
    ]);
  });
});
