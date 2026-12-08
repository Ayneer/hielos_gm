import { spawnSync } from 'node:child_process';
import { readFileSync } from 'node:fs';
import { join } from 'node:path';

const projectRoot = join(__dirname, '..', '..', '..');
const fixtureConfig = join(
  projectRoot,
  'tests',
  'nfr-tst-002',
  'coverage-fixture',
  'jest.config.js',
);
const jestBin = require.resolve('jest/bin/jest', { paths: [projectRoot] });

interface CoverageRun {
  status: number | null;
  output: string;
}

interface JestConfig {
  collectCoverageFrom: string[];
  coverageThreshold: { global: { lines: number; branches: number } };
  testPathIgnorePatterns: string[];
}

// Runs Jest in another process on one scenario of the sample project, with the real threshold.
function runScenario(scenario: string): CoverageRun {
  const result = spawnSync(
    process.execPath,
    [jestBin, '--config', fixtureConfig, '--coverage', '--ci', '--colors=false'],
    {
      cwd: projectRoot,
      encoding: 'utf8',
      env: { ...process.env, COVERAGE_SCENARIO: scenario },
    },
  );
  return { status: result.status, output: `${result.stdout}${result.stderr}` };
}

function loadJestConfig(): JestConfig {
  return jest.requireActual<JestConfig>(join(projectRoot, 'jest.config.js'));
}

describe('NFR-TST-002 coverage gate', () => {
  jest.setTimeout(120_000);

  it('NFR-TST-002 fails when line coverage is below 80 %', () => {
    const run = runScenario('lines-below');

    expect(run.output).toMatch(
      /Coverage for lines \(75%\) does not meet "global" threshold \(80%\)/,
    );
    expect(run.output).not.toMatch(/Coverage for branches/);
    expect(run.status).not.toBe(0);
  });

  it('NFR-TST-002 fails when branch coverage is below 80 %', () => {
    const run = runScenario('branches-below');

    expect(run.output).toMatch(
      /Coverage for branches \(77\.77%\) does not meet "global" threshold \(80%\)/,
    );
    expect(run.output).not.toMatch(/Coverage for lines/);
    expect(run.status).not.toBe(0);
  });

  it('NFR-TST-002 passes with exactly 80 % of lines and branches', () => {
    const run = runScenario('at-minimum');

    expect(run.output).toMatch(/Branches\s*:\s*80%/);
    expect(run.output).toMatch(/Lines\s*:\s*80%/);
    expect(run.output).not.toMatch(/does not meet/);
    expect(run.status).toBe(0);
  });

  it('NFR-TST-002 passes with full coverage', () => {
    const run = runScenario('full');

    expect(run.output).toMatch(/Lines\s*:\s*100%/);
    expect(run.status).toBe(0);
  });

  it('NFR-TST-002 requires 80 % of lines and branches for the whole project', () => {
    expect(loadJestConfig().coverageThreshold).toEqual({ global: { lines: 80, branches: 80 } });
  });

  it('NFR-TST-002 measures every source file, including files no test loads', () => {
    expect(loadJestConfig().collectCoverageFrom).toEqual([
      'src/**/*.ts',
      '!src/**/*.spec.ts',
      'eslint-rules/**/*.js',
      '*.config.{js,ts}',
    ]);
  });

  it('NFR-TST-002 keeps sample projects and browser tests out of the unit test run', () => {
    expect(loadJestConfig().testPathIgnorePatterns).toEqual(['<rootDir>/tests/', '<rootDir>/e2e/']);
  });

  it('NFR-TST-002 measures coverage in the verification command', () => {
    const packageJson = JSON.parse(readFileSync(join(projectRoot, 'package.json'), 'utf8')) as {
      scripts: Record<string, string>;
    };

    expect(packageJson.scripts['verify']).toContain('ng test --coverage');
  });
});
