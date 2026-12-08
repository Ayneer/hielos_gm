import { execFileSync } from 'node:child_process';
import { readFileSync } from 'node:fs';
import { join } from 'node:path';
import { parse } from 'yaml';

// NFR-TST-003: no change is merged if the frontend does not build, a test fails or coverage drops
// below 80 %. The GitHub Actions workflow (ADR-002) runs the same command as a developer machine;
// these rules read the real workflow and reject any change that would weaken it.

const projectRoot = join(__dirname, '..', '..', '..');
const workflowPath = join(projectRoot, '..', '.github', 'workflows', 'verify.yml');

type YamlMap = Record<string, unknown>;

interface Step extends YamlMap {
  run?: string;
  uses?: string;
  with?: YamlMap;
  'working-directory'?: string;
}

interface Job extends YamlMap {
  name?: string;
  defaults?: { run?: { 'working-directory'?: string } };
  env?: YamlMap;
  steps?: Step[];
}

interface Workflow extends YamlMap {
  on?: unknown;
  jobs?: Record<string, Job>;
}

function readWorkflow(): Workflow {
  return parse(readFileSync(workflowPath, 'utf8')) as Workflow;
}

function asMap(value: unknown): YamlMap {
  return typeof value === 'object' && value !== null && !Array.isArray(value)
    ? (value as YamlMap)
    : {};
}

// GitHub accepts one event, a list of events or a map of events with their filters.
function triggers(workflow: Workflow): YamlMap {
  const on = workflow.on;
  if (typeof on === 'string') {
    return { [on]: null };
  }
  if (Array.isArray(on)) {
    return Object.fromEntries(on.map((event) => [String(event), null]));
  }
  return asMap(on);
}

function hasAny(value: unknown, ...keys: string[]): boolean {
  return keys.some((key) => key in asMap(value));
}

function runsOnPushToMain(on: YamlMap): boolean {
  if (!('push' in on)) {
    return false;
  }
  const push = asMap(on['push']);
  const branches = push['branches'];
  return (
    !('branches-ignore' in push) &&
    (branches === undefined ||
      branches === 'main' ||
      (Array.isArray(branches) && branches.includes('main')))
  );
}

function stepsOf(job: Job | undefined): Step[] {
  return job?.steps ?? [];
}

// Shell commands of the frontend job that run in the frontend folder.
function frontendRuns(workflow: Workflow): string[] {
  const job = workflow.jobs?.['frontend'];
  const jobFolder = job?.defaults?.run?.['working-directory'];
  return stepsOf(job)
    .filter(
      (step) => step.run !== undefined && (step['working-directory'] ?? jobFolder) === 'frontend',
    )
    .map((step) => String(step.run).trim());
}

function continuesOnError(item: YamlMap): boolean {
  return 'continue-on-error' in item && item['continue-on-error'] !== false;
}

const ignoredFailure = /\|\|\s*(?:true\b|exit\s+0\b|:(?=\s|$))/m;

function violations(workflow: Workflow): string[] {
  const on = triggers(workflow);
  const jobs = Object.values(workflow.jobs ?? {});
  const frontend = workflow.jobs?.['frontend'];
  const runs = frontendRuns(workflow);
  const rules: Record<string, boolean> = {
    runsOnPullRequest:
      'pull_request' in on && !hasAny(on['pull_request'], 'branches', 'branches-ignore'),
    runsOnPushToMain: runsOnPushToMain(on),
    noPathFilters: Object.values(on).every((trigger) => !hasAny(trigger, 'paths', 'paths-ignore')),
    frontendJob: frontend?.name === 'frontend',
    frontendNode: stepsOf(frontend).some(
      (step) =>
        String(step.uses).startsWith('actions/setup-node@') &&
        step.with?.['node-version-file'] === 'frontend/.nvmrc',
    ),
    frontendInstall: runs.includes('npm ci'),
    frontendBrowser: runs.includes('npx playwright install --with-deps chromium'),
    frontendVerify: runs.includes('npm run verify'),
    frontendCi: String(frontend?.env?.['CI']) === 'true',
    noContinueOnError: jobs.every(
      (job) => !continuesOnError(job) && stepsOf(job).every((step) => !continuesOnError(step)),
    ),
    noIgnoredFailure: jobs.every((job) =>
      stepsOf(job).every(
        (step) => step.run === undefined || !ignoredFailure.test(String(step.run)),
      ),
    ),
  };
  return Object.entries(rules)
    .filter(([, satisfied]) => !satisfied)
    .map(([rule]) => rule)
    .sort();
}

// Files under the given paths that exist on disk but that git ignores. The job only sees what git
// tracks, so an ignored source file builds on a developer machine and breaks the clean checkout.
// execFileSync throws if git is missing or fails, so the check never passes silently.
function ignoredFiles(...paths: string[]): string {
  return execFileSync(
    'git',
    ['ls-files', '--others', '--ignored', '--exclude-standard', '--', ...paths],
    { cwd: projectRoot, encoding: 'utf8' },
  );
}

function ignoredSourcesProblem(output: string): string | undefined {
  const files = output
    .split(/\r?\n/)
    .map((line) => line.trim())
    .filter((line) => line !== '');
  if (files.length === 0) {
    return undefined;
  }
  return (
    `${files.length} source files are ignored by git; fix the .gitignore rule that matches them ` +
    `(git check-ignore -v <file>) and add them: ${files.join(', ')}`
  );
}

// Returns a copy of the real workflow changed by `change`, so each case breaks it in one way only.
function brokenWorkflow(change: (workflow: Workflow) => void): Workflow {
  const workflow = readWorkflow();
  change(workflow);
  return workflow;
}

function frontendJob(workflow: Workflow): Job {
  return workflow.jobs?.['frontend'] as Job;
}

function frontendStep(workflow: Workflow, run: string): Step {
  return stepsOf(frontendJob(workflow)).find((step) => step.run === run) as Step;
}

describe('NFR-TST-003 continuous verification of the frontend', () => {
  it('NFR-TST-003 verifies the frontend on every change in the real workflow', () => {
    expect(violations(readWorkflow())).toEqual([]);
  });

  it('NFR-TST-003 installs, downloads the browser and runs the full verification, in that order', () => {
    expect(frontendRuns(readWorkflow())).toEqual([
      'npm ci',
      'npx playwright install --with-deps chromium',
      'npm run verify',
    ]);
  });

  it('NFR-TST-003 keeps the Playwright report of a failed run', () => {
    const upload = stepsOf(frontendJob(readWorkflow())).find((step) =>
      String(step.uses).startsWith('actions/upload-artifact@'),
    );

    expect(upload).toMatchObject({ if: 'failure()', with: { path: 'frontend/playwright-report' } });
  });

  it('NFR-TST-003 keeps every source file tracked by git', () => {
    const sources = ['src', 'e2e', 'tests', 'eslint-rules', 'public'];

    expect(ignoredSourcesProblem(ignoredFiles(...sources))).toBeUndefined();
  });

  it('NFR-TST-003 accepts a list without ignored source files', () => {
    expect(ignoredSourcesProblem('')).toBeUndefined();
    expect(ignoredSourcesProblem('\n')).toBeUndefined();
  });

  it('NFR-TST-003 rejects and lists ignored source files', () => {
    const problem = ignoredSourcesProblem('src/app/out/sale.model.ts\r\ne2e/bin/sale.e2e.ts\n');

    expect(problem).toContain('2 source files are ignored by git');
    expect(problem).toContain('src/app/out/sale.model.ts, e2e/bin/sale.e2e.ts');
    expect(problem).toContain('.gitignore');
  });

  it('NFR-TST-003 understands the list form of the triggers', () => {
    const workflow = brokenWorkflow((w) => {
      w.on = ['pull_request', 'push'];
    });

    expect(violations(workflow)).toEqual([]);
  });

  it.each<[string, (workflow: Workflow) => void, string[]]>([
    [
      'without pull requests',
      (w) => {
        delete asMap(w.on)['pull_request'];
      },
      ['runsOnPullRequest'],
    ],
    [
      'with pull requests to main only',
      (w) => {
        asMap(w.on)['pull_request'] = { branches: ['main'] };
      },
      ['runsOnPullRequest'],
    ],
    [
      'without pushes to main',
      (w) => {
        asMap(w.on)['push'] = { branches: ['develop'] };
      },
      ['runsOnPushToMain'],
    ],
    [
      'with a path filter on pull requests',
      (w) => {
        asMap(w.on)['pull_request'] = { paths: ['frontend/**'] };
      },
      ['noPathFilters'],
    ],
    [
      'with ignored paths on pushes',
      (w) => {
        asMap(w.on)['push'] = { branches: ['main'], 'paths-ignore': ['docs/**'] };
      },
      ['noPathFilters'],
    ],
    [
      'without a frontend job',
      (w) => {
        delete w.jobs?.['frontend'];
      },
      [
        'frontendBrowser',
        'frontendCi',
        'frontendInstall',
        'frontendJob',
        'frontendNode',
        'frontendVerify',
      ],
    ],
    [
      'with another name for the frontend check',
      (w) => {
        frontendJob(w).name = 'Frontend build';
      },
      ['frontendJob'],
    ],
    [
      'with another Node version than .nvmrc',
      (w) => {
        const setup = stepsOf(frontendJob(w)).find((s) =>
          String(s.uses).startsWith('actions/setup-node@'),
        );
        (setup as Step).with = { 'node-version': '24' };
      },
      ['frontendNode'],
    ],
    [
      'with npm install instead of npm ci',
      (w) => {
        frontendStep(w, 'npm ci').run = 'npm install';
      },
      ['frontendInstall'],
    ],
    [
      'without the browser of the end to end tests',
      (w) => {
        frontendJob(w).steps = stepsOf(frontendJob(w)).filter(
          (s) => !String(s.run).includes('playwright'),
        );
      },
      ['frontendBrowser'],
    ],
    [
      'with the unit tests only',
      (w) => {
        frontendStep(w, 'npm run verify').run = 'npm test';
      },
      ['frontendVerify'],
    ],
    [
      'outside the frontend folder',
      (w) => {
        frontendJob(w).defaults = { run: { 'working-directory': '.' } };
      },
      ['frontendBrowser', 'frontendInstall', 'frontendVerify'],
    ],
    [
      'without the CI flag',
      (w) => {
        delete frontendJob(w).env;
      },
      ['frontendCi'],
    ],
    [
      'with a step that continues on error',
      (w) => {
        frontendStep(w, 'npm run verify')['continue-on-error'] = true;
      },
      ['noContinueOnError'],
    ],
    [
      'with a job that continues on error',
      (w) => {
        frontendJob(w)['continue-on-error'] = '${{ true }}';
      },
      ['noContinueOnError'],
    ],
    [
      'with a command that hides its failure',
      (w) => {
        const backend = w.jobs?.['backend'] as Job;
        stepsOf(backend).push({ run: './gradlew dependencies || true' });
      },
      ['noIgnoredFailure'],
    ],
    [
      'with a command that hides its failure with exit 0',
      (w) => {
        frontendStep(w, 'npm run verify').run = 'npm run verify || exit 0';
      },
      ['frontendVerify', 'noIgnoredFailure'],
    ],
  ])('NFR-TST-003 rejects a workflow %s', (description, change, expected) => {
    expect(violations(brokenWorkflow(change))).toEqual(expected);
  });
});
