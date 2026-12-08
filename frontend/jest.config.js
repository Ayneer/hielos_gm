// @ts-check
'use strict';

// Jest settings that @angular-builders/jest merges with its own defaults (NFR-TST-002).
// `ng test --coverage` fails when lines or branches of the whole project drop below 80 %;
// 100 % is the target.

/** @type {import('jest').Config['coverageThreshold']} */
const coverageThreshold = { global: { lines: 80, branches: 80 } };

/** @type {import('jest').Config} */
module.exports = {
  // Every source file counts, even when no test loads it.
  collectCoverageFrom: [
    'src/**/*.ts',
    '!src/**/*.spec.ts',
    'eslint-rules/**/*.js',
    '*.config.{js,ts}',
  ],
  coverageThreshold,
  // Sample projects for the coverage gate and Playwright tests do not run as unit tests.
  testPathIgnorePatterns: ['<rootDir>/tests/', '<rootDir>/e2e/'],
  // @angular-builders/jest 22.0.1 passes the deprecated ts-jest option `isolatedModules: true`,
  // which prints a warning on every run. The builder deep-merges this file into its defaults, so
  // the option can only be set, not removed: `false` turns the warning off. Tests still compile
  // file by file without type checking, because ts-jest 29.4 takes `isolatedModules: true` from
  // tsconfig.json (inherited by tsconfig.spec.json), as before; `ng build` checks the types of
  // the application code.
  // Remove this entry when the builder stops passing the option.
  transform: {
    '^.+\\.(ts|js|mjs|html|svg)$': ['jest-preset-angular', { isolatedModules: false }],
  },
};
