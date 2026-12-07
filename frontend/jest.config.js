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
};
