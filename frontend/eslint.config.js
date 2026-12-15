// @ts-check
'use strict';

const { defineConfig, globalIgnores } = require('eslint/config');
const angular = require('angular-eslint');
const tseslint = require('typescript-eslint');
const prettier = require('eslint-config-prettier');
const boundaries = require('eslint-plugin-boundaries');
const layerNaming = require('./eslint-rules/layer-naming.js');
const singleModelExport = require('./eslint-rules/single-model-export.js');

// Identifiers use plain ASCII letters: no accents and no ñ (NFR-MNT-001).
const ascii = { regex: '^[\\x20-\\x7E]+$', match: true };

// Contracts and API types share the `interfaces` folder in features and in shared.
function interfaceLayers(folder) {
  return [
    { folder, file: '*.service.interface.ts', classSuffix: 'Service' },
    { folder, file: '*.dto.ts', classSuffix: 'Dto', typeSuffix: 'Dto' },
  ];
}

// Folder table for the layer naming rule: folders and names from ADR-001, section 2.
// ADR-001 gives no suffix for shared pipes and directives, so only their folders are listed.
const layerTable = {
  sourceRoot: 'src/app',
  layers: [
    { folder: 'features/*/model', file: '*.model.ts' },
    ...interfaceLayers('features/*/interfaces'),
    { folder: 'features/*/mappers', file: '*.mapper.ts', classSuffix: 'Mapper' },
    { folder: 'features/*/services', file: '*-http.service.ts', classSuffix: 'HttpService' },
    { folder: 'features/*/use-cases', file: '*.use-case.ts', classSuffix: 'UseCase' },
    { folder: 'features/*/presenters', file: '*.presenter.ts', classSuffix: 'Presenter' },
    { folder: 'features/*/pages', file: '*.page.ts', classSuffix: 'Page' },
    { folder: 'features/*/components', file: '*.component.ts', classSuffix: 'Component' },
    { folder: 'features/*/arguments', file: '*.args.ts', classSuffix: 'Args', typeSuffix: 'Args' },
    {
      folder: 'features/*/config',
      file: '{module}.config.ts',
      exportedFunction: 'provide{Module}Feature',
    },
    { folder: 'layouts', file: '*.layout.ts', classSuffix: 'Layout' },
    { folder: 'shared/components', file: '*.component.ts', classSuffix: 'Component' },
    { folder: 'shared/arguments', file: '*.args.ts', classSuffix: 'Args', typeSuffix: 'Args' },
    { folder: 'shared/helpers', file: '*.helper.ts' },
    ...interfaceLayers('shared/interfaces'),
    { folder: 'shared/model', file: '*.model.ts' },
  ],
  closedFolders: [
    {
      folder: '',
      folders: ['core', 'layouts', 'shared', 'features'],
      files: ['app.ts', 'app.config.ts', 'app.routes.ts'],
    },
    {
      folder: 'shared',
      folders: ['components', 'arguments', 'helpers', 'interfaces', 'model', 'pipes', 'directives'],
      files: [],
    },
    {
      folder: 'features/*',
      folders: [
        'model',
        'interfaces',
        'mappers',
        'services',
        'use-cases',
        'presenters',
        'pages',
        'components',
        'arguments',
        'config',
      ],
      files: ['{module}.routes.ts'],
    },
  ],
};

// Module boundaries (NFR-MNT-002): one element per layer of ADR-001, section 2. Feature layers
// capture their module, so a dependency between them is allowed only inside the same module.
const featureLayers = [
  'model',
  'interfaces',
  'mappers',
  'services',
  'use-cases',
  'presenters',
  'pages',
  'components',
  'arguments',
  'config',
];

function element(type, folder, capture) {
  const pattern = ['src/app', folder].filter((part) => part !== '').join('/');
  return { type, pattern, capture, partialMatch: false, stopMatching: true };
}

// Elements match folders and the first matching entry wins: layers before the module folder, and
// the module folder before the application root. File categories tell apart the routes file of a
// module, the root files and the tests.
const boundaryElements = [
  ...featureLayers.map((layer) => element(layer, `features/*/${layer}`, ['module'])),
  element('module', 'features/*', ['module']),
  element('core-connection', 'core/connection'),
  element('core', 'core'),
  element('layouts', 'layouts'),
  element('shared-model', 'shared/model'),
  element('shared-interfaces', 'shared/interfaces'),
  element('shared', 'shared'),
  element('app', ''),
];
const boundaryFiles = [
  { pattern: '**/*.spec.ts', category: 'test' },
  { pattern: 'src/app/features/*/*.routes.ts', category: 'routes' },
  { pattern: 'src/app/*.ts', category: 'root' },
];

const sameModule = { module: '{{ from.element.captured.module }}' };
const shared = ['shared', 'shared-model', 'shared-interfaces'];
// core/connection is part of core; it is its own element only because pages may use it.
const core = ['core', 'core-connection'];
const packages = { module: { origin: ['external', 'core'] } };

function layer(type) {
  return { element: { type } };
}

function allow(from, ...targets) {
  return { from, allow: targets.map((to) => ({ to })) };
}

// Each layer may use its own layer; every layer that may use `model` may also use `shared/model`.
function featureLayer(type, sameModuleTargets, otherTargets = []) {
  return allow(
    layer(type),
    { element: { types: [type, ...sameModuleTargets], captured: sameModule } },
    ...otherTargets.map((target) => layer(target)),
    packages,
  );
}

// Allowed dependencies: the table of ADR-001, section 2, with its notes of 2026-12-07. Anything
// not listed here is rejected.
const boundaryPolicies = [
  allow(
    layer('model'),
    { element: { type: 'model', captured: sameModule } },
    layer('shared-model'),
  ),
  featureLayer('interfaces', ['model'], ['shared-model', 'shared-interfaces']),
  featureLayer('mappers', ['model', 'interfaces'], ['shared-model']),
  featureLayer('services', ['interfaces', 'mappers', 'model'], ['shared-model', ...core]),
  featureLayer('use-cases', ['interfaces', 'model'], ['shared-model']),
  featureLayer('presenters', ['use-cases', 'model', 'arguments'], ['shared-model']),
  // NFR-UX-003: a page may read the connection status to disable its Save button.
  featureLayer('pages', ['presenters', 'components', 'arguments'], [...shared, 'core-connection']),
  featureLayer('components', ['arguments', 'model'], shared),
  featureLayer('arguments', ['model'], ['shared-model']),
  featureLayer('config', ['interfaces', 'services', 'use-cases']),
  allow(
    { element: { type: 'module' }, file: { categories: 'routes' } },
    { element: { types: ['pages', 'config'], captured: sameModule } },
    packages,
  ),
  allow(layer('shared-model'), layer('shared-model')),
  allow(layer('shared-interfaces'), ...shared.map(layer), packages),
  allow(layer('shared'), ...shared.map(layer), packages),
  ...core.map((type) => allow(layer(type), ...[...core, ...shared].map(layer), packages)),
  allow(layer('layouts'), ...['layouts', ...core, ...shared].map(layer), packages),
  allow(
    { element: { type: 'app' }, file: { categories: 'root' } },
    ...['app', ...core, 'layouts', ...shared].map(layer),
    packages,
  ),
  // The root files reach a module only by loading its routes file lazily.
  {
    from: { element: { type: 'app' }, file: { categories: 'root' } },
    allow: {
      to: { element: { type: 'module' }, file: { categories: 'routes' } },
      dependency: { nodeKind: 'dynamic-import' },
    },
  },
  // A test may use any layer of its own module to build test doubles.
  {
    from: { element: { types: [...featureLayers, 'module'] }, file: { categories: 'test' } },
    allow: { to: { element: { types: [...featureLayers, 'module'], captured: sameModule } } },
  },
];

// Browser storage that could keep a password after the page closes (NFR-SEC-001).
const browserStorage = ['localStorage', 'sessionStorage', 'indexedDB', 'caches', 'cookieStore'];
const storageMessage =
  'Use the browser storage only from src/app/core/storage, and never for a password (NFR-SEC-001).';

function restrictedGlobal(name) {
  return { name, message: storageMessage };
}

function restrictedProperty(object, property) {
  return { object, property, message: storageMessage };
}

module.exports = defineConfig([
  globalIgnores(['dist/', 'coverage/', '.angular/']),
  {
    files: ['**/*.ts'],
    extends: [tseslint.configs.recommended, angular.configs.tsRecommended, prettier],
    processor: angular.processInlineTemplates,
    rules: {
      '@angular-eslint/component-selector': [
        'error',
        { type: 'element', prefix: 'app', style: 'kebab-case' },
      ],
      '@angular-eslint/directive-selector': [
        'error',
        { type: 'attribute', prefix: 'app', style: 'camelCase' },
      ],
      '@typescript-eslint/naming-convention': [
        'error',
        { selector: 'default', format: ['camelCase'], custom: ascii },
        { selector: 'import', format: ['camelCase', 'PascalCase'], custom: ascii },
        {
          selector: 'variable',
          format: ['camelCase', 'PascalCase', 'UPPER_CASE'],
          custom: ascii,
        },
        { selector: 'typeLike', format: ['PascalCase'], custom: ascii },
        { selector: 'enumMember', format: ['PascalCase', 'UPPER_CASE'], custom: ascii },
        {
          selector: 'classProperty',
          modifiers: ['static', 'readonly'],
          format: ['camelCase', 'UPPER_CASE'],
          custom: ascii,
        },
        {
          selector: ['objectLiteralProperty', 'typeProperty'],
          format: ['camelCase', 'PascalCase', 'UPPER_CASE'],
          custom: ascii,
        },
        {
          selector: ['objectLiteralProperty', 'typeProperty'],
          modifiers: ['requiresQuotes'],
          format: null,
        },
      ],
    },
  },
  {
    files: ['src/**/*.spec.ts'],
    rules: {
      // Specs load the CommonJS lint configuration so that Jest measures its coverage.
      '@typescript-eslint/no-require-imports': [
        'error',
        { allow: ['/eslint\\.config\\.js$', '/eslint-rules/[^/]+\\.js$'] },
      ],
    },
  },
  {
    // NFR-SEC-001: the application does not log to the console, where a password could end up in
    // a screenshot or a bug report. Tests may use it.
    files: ['src/app/**/*.ts'],
    ignores: ['src/**/*.spec.ts'],
    rules: { 'no-console': 'error' },
  },
  {
    // NFR-SEC-001: the browser storage is reached only from the single service in core/storage,
    // with its keys declared one by one, and never holds a password (ADR-001, section 2).
    files: ['src/app/**/*.ts'],
    ignores: ['src/**/*.spec.ts', 'src/app/core/storage/**'],
    rules: {
      'no-restricted-globals': ['error', ...browserStorage.map(restrictedGlobal)],
      'no-restricted-properties': [
        'error',
        ...['window', 'globalThis', 'self'].flatMap((object) =>
          browserStorage.map((property) => restrictedProperty(object, property)),
        ),
        restrictedProperty('document', 'cookie'),
      ],
    },
  },
  {
    files: ['src/app/**/*.ts'],
    plugins: { local: { rules: { 'layer-naming': layerNaming } } },
    rules: { 'local/layer-naming': ['error', layerTable] },
  },
  {
    // A model file exports one class or enum and nothing else (ADR-001, section 2).
    files: ['src/app/**/model/*.model.ts'],
    ignores: ['src/**/*.spec.ts'],
    plugins: { model: { rules: { 'single-export': singleModelExport } } },
    rules: { 'model/single-export': 'error' },
  },
  {
    files: ['src/app/**/*.ts'],
    plugins: { boundaries },
    settings: {
      'boundaries/root-path': __dirname,
      'boundaries/dependency-nodes': ['import', 'dynamic-import', 'export'],
      'boundaries/elements': boundaryElements,
      'boundaries/files': boundaryFiles,
      'import/resolver': { node: { extensions: ['.ts', '.js'] } },
    },
    rules: {
      'boundaries/dependencies': [
        'error',
        { default: 'disallow', checkAllOrigins: true, policies: boundaryPolicies },
      ],
      'boundaries/no-unknown-dependencies': 'error',
    },
  },
  {
    files: ['**/*.html'],
    extends: [angular.configs.templateRecommended, angular.configs.templateAccessibility],
  },
  {
    files: ['**/*.js'],
    languageOptions: {
      sourceType: 'commonjs',
      globals: { __dirname: 'readonly', module: 'writable', require: 'readonly' },
    },
    rules: { 'no-undef': 'error', 'no-unused-vars': 'error' },
  },
  {
    // Sample projects that the coverage gate runs with Jest in another process (NFR-TST-002).
    files: ['tests/**/*.js'],
    languageOptions: { globals: { process: 'readonly', test: 'readonly', expect: 'readonly' } },
  },
]);
