// @ts-check
'use strict';

// Sample project for coverage-gate.spec.ts (NFR-TST-002). It applies the real
// coverage threshold of the frontend to one scenario chosen by COVERAGE_SCENARIO.
const { join } = require('node:path');
const { tmpdir } = require('node:os');
const { coverageThreshold } = require('../../../jest.config.js');

const scenario = process.env['COVERAGE_SCENARIO'];
if (!scenario) {
  throw new Error('Set COVERAGE_SCENARIO to the name of a scenario file');
}

/** @type {import('jest').Config} */
module.exports = {
  rootDir: __dirname,
  testEnvironment: 'node',
  testMatch: [`<rootDir>/${scenario}.fixture-test.js`],
  collectCoverageFrom: [`<rootDir>/${scenario}.js`],
  coverageThreshold,
  coverageReporters: ['text-summary'],
  coverageDirectory: join(tmpdir(), 'hielos-gm-coverage-fixture', scenario),
  cache: false,
};
