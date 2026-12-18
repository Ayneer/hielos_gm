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

// REFACTOR-frontend-page-folders: in a module, the contract of a service sits at the root of
// `interfaces`, and the bodies that go to the API and come back sit in `requests` and `responses`.
function featureInterfaceLayers(folder) {
  return [
    { folder, file: '*.service.interface.ts', classSuffix: 'Service' },
    {
      folder: `${folder}/requests`,
      file: '*-request.dto.ts',
      classSuffix: 'RequestDto',
      typeSuffix: 'RequestDto',
    },
    {
      folder: `${folder}/responses`,
      file: '*-response.dto.ts',
      classSuffix: 'ResponseDto',
      typeSuffix: 'ResponseDto',
    },
  ];
}

// The layers that a page and the shared folder of a module have in common.
function featureScopeLayers(scope) {
  return [
    { folder: `${scope}/model`, file: '*.model.ts' },
    ...featureInterfaceLayers(`${scope}/interfaces`),
    { folder: `${scope}/mappers`, file: '*.mapper.ts', classSuffix: 'Mapper' },
    { folder: `${scope}/services`, file: '*-http.service.ts', classSuffix: 'HttpService' },
    // ADR-008: components live each in a folder with their name.
    {
      folder: `${scope}/components`,
      file: '*.component.ts',
      classSuffix: 'Component',
      ownFolder: true,
    },
    { folder: `${scope}/arguments`, file: '*.args.ts', classSuffix: 'Args', typeSuffix: 'Args' },
  ];
}

// REFACTOR-frontend-page-folders: each page of a module is the root folder of its use case, with
// all its layers inside (features/<module>/pages/<page>/); what two or more pages use lives in
// the shared folder of the module (features/<module>/shared/).
const pageFolder = 'features/*/pages/*';
const moduleSharedFolder = 'features/*/shared';

// Folder table for the layer naming rule: folders and names from ADR-001, section 2.
// ADR-001 gives no suffix for shared pipes and directives, so only their folders are listed.
const layerTable = {
  sourceRoot: 'src/app',
  layers: [
    { folder: pageFolder, file: '*.page.ts', classSuffix: 'Page', ownFolder: true },
    ...featureScopeLayers(pageFolder),
    // Each use case lives in a folder with its name.
    {
      folder: `${pageFolder}/use-cases`,
      file: '*.use-case.ts',
      classSuffix: 'UseCase',
      ownFolder: true,
    },
    // ADR-008: presenters live each in a folder with their name. The interface of their view,
    // which the page implements, is a contract of the page, so it lives in its interfaces
    // (ADR-001, section 2).
    {
      folder: `${pageFolder}/presenters`,
      file: '*.presenter.ts',
      classSuffix: 'Presenter',
      ownFolder: true,
    },
    { folder: `${pageFolder}/interfaces`, file: '*.view.ts', typeSuffix: 'View' },
    ...featureScopeLayers(moduleSharedFolder),
    {
      folder: 'features/*/config',
      file: '{module}.config.ts',
      exportedFunction: 'provide{Module}Feature',
    },
    { folder: 'layouts', file: '*.layout.ts', classSuffix: 'Layout', ownFolder: true },
    {
      folder: 'shared/components',
      file: '*.component.ts',
      classSuffix: 'Component',
      ownFolder: true,
    },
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
    // ADR-008: shared components go in one folder per level of atomic design, and a module keeps
    // only its organisms; its atoms and molecules would be shared ones.
    { folder: 'shared/components', folders: ['atoms', 'molecules', 'organisms'], files: [] },
    // A module holds its routes, its configuration, its shared folder and one folder per page.
    { folder: 'features/*', folders: ['shared', 'pages', 'config'], files: ['{module}.routes.ts'] },
    { folder: 'features/*/pages', folders: ['*'], files: [] },
    {
      folder: pageFolder,
      folders: [
        'model',
        'interfaces',
        'mappers',
        'services',
        'use-cases',
        'presenters',
        'components',
        'arguments',
      ],
      files: ['*.page.ts'],
    },
    {
      folder: moduleSharedFolder,
      folders: ['model', 'interfaces', 'mappers', 'services', 'components', 'arguments'],
      files: [],
    },
    ...[pageFolder, moduleSharedFolder].flatMap((scope) => [
      { folder: `${scope}/components`, folders: ['organisms'], files: [] },
      { folder: `${scope}/interfaces`, folders: ['requests', 'responses'], files: ['*'] },
    ]),
  ],
};

// Module boundaries (NFR-MNT-002): one element per layer of ADR-001, section 2. The layers of a
// page capture their module and their page, so a dependency between them is allowed only inside
// the same page; the layers of the shared folder of a module capture their module, so every page
// of that module, and no other, may use them.
// The view of a presenter is a file element of its own inside the interfaces of its page, so the
// presenter and the page may use it without reaching the service contracts.
const pageLayers = [
  'model',
  'interfaces',
  'mappers',
  'services',
  'use-cases',
  'presenters',
  'components',
  'arguments',
];
const moduleSharedLayers = [
  'model',
  'interfaces',
  'mappers',
  'services',
  'components',
  'arguments',
];

function moduleShared(type) {
  return `module-shared-${type}`;
}

const featureTypes = [
  'views',
  ...pageLayers,
  'page',
  ...moduleSharedLayers.map(moduleShared),
  'config',
  'module',
];

function element(type, folder, capture) {
  const pattern = ['src/app', folder].filter((part) => part !== '').join('/');
  return { type, pattern, capture, partialMatch: false, stopMatching: true };
}

function fileElement(type, file, capture) {
  return { type, pattern: `src/app/${file}`, capture, mode: 'full', stopMatching: true };
}

// Elements match folders and the first matching entry wins: page layers before the page folder,
// and the module folder before the application root. File categories tell apart the routes file
// of a module, the root files and the tests.
const boundaryElements = [
  fileElement('views', `${pageFolder}/interfaces/*.view.ts`, ['module', 'page', 'view']),
  ...pageLayers.map((type) => element(type, `${pageFolder}/${type}`, ['module', 'page'])),
  element('page', pageFolder, ['module', 'page']),
  ...moduleSharedLayers.map((type) =>
    element(moduleShared(type), `${moduleSharedFolder}/${type}`, ['module']),
  ),
  element('config', 'features/*/config', ['module']),
  element('module', 'features/*', ['module']),
  element('core-connection', 'core/connection'),
  element('core-config', 'core/config'),
  element('core-guards', 'core/guards'),
  element('core', 'core'),
  element('layouts', 'layouts'),
  element('shared-model', 'shared/model'),
  element('shared-interfaces', 'shared/interfaces'),
  element('shared-atoms', 'shared/components/atoms'),
  element('shared-molecules', 'shared/components/molecules'),
  element('shared-organisms', 'shared/components/organisms'),
  element('shared', 'shared'),
  element('app', ''),
];
const boundaryFiles = [
  { pattern: '**/*.spec.ts', category: 'test' },
  { pattern: 'src/app/features/*/*.routes.ts', category: 'routes' },
  { pattern: 'src/app/*.ts', category: 'root' },
];

const sameModule = { module: '{{ from.element.captured.module }}' };
const samePage = { ...sameModule, page: '{{ from.element.captured.page }}' };
// Shared code without components: helpers, arguments, pipes, directives, model and interfaces.
const sharedBase = ['shared', 'shared-model', 'shared-interfaces'];
// ADR-008: the levels of atomic design in shared, from the smallest.
const sharedComponents = ['shared-atoms', 'shared-molecules', 'shared-organisms'];
const shared = [...sharedBase, ...sharedComponents];
// core/connection and core/config are part of core; they are their own elements only because
// pages may use them. core/guards, for the same reason, because routes files may use them.
const core = ['core', 'core-connection', 'core-config', 'core-guards'];
const packages = { module: { origin: ['external', 'core'] } };

function layer(type) {
  return { element: { type } };
}

function allow(from, ...targets) {
  return { from, allow: targets.map((to) => ({ to })) };
}

// A layer of a page may use its own layer and the listed layers of the same page, and the same
// layers in the shared folder of its module.
function pageLayer(type, pageTargets, otherTargets) {
  const sameLayers = [type, ...pageTargets];
  return allow(
    layer(type),
    { element: { types: sameLayers, captured: samePage } },
    {
      element: {
        types: sameLayers.filter((t) => moduleSharedLayers.includes(t)).map(moduleShared),
        captured: sameModule,
      },
    },
    ...otherTargets.map((target) => layer(target)),
    packages,
  );
}

// A layer of the shared folder of a module follows the same table, inside that shared folder.
function moduleSharedLayer(type, sharedTargets, otherTargets) {
  return allow(
    layer(moduleShared(type)),
    { element: { types: [type, ...sharedTargets].map(moduleShared), captured: sameModule } },
    ...otherTargets.map((target) => layer(target)),
    packages,
  );
}

// Allowed dependencies: the table of ADR-001, section 2, with its notes of 2026-12-07. Anything
// not listed here is rejected.
const boundaryPolicies = [
  allow(
    layer('model'),
    { element: { type: 'model', captured: samePage } },
    { element: { type: moduleShared('model'), captured: sameModule } },
    layer('shared-model'),
  ),
  pageLayer('interfaces', ['model'], ['shared-model', 'shared-interfaces']),
  pageLayer('mappers', ['model', 'interfaces'], ['shared-model']),
  pageLayer('services', ['interfaces', 'mappers', 'model'], ['shared-model', ...core]),
  pageLayer('use-cases', ['interfaces', 'model'], ['shared-model']),
  pageLayer('presenters', ['use-cases', 'model', 'arguments'], ['shared-model']),
  allow(layer('presenters'), { element: { type: 'views', captured: samePage } }),
  allow(
    layer('views'),
    { element: { types: ['model', 'arguments'], captured: samePage } },
    {
      element: { types: ['model', 'arguments'].map(moduleShared), captured: sameModule },
    },
    layer('shared-model'),
  ),
  // ADR-008: the components of a module are organisms, built from the shared components.
  pageLayer('components', ['arguments', 'model'], shared),
  pageLayer('arguments', ['model'], ['shared-model']),
  // NFR-UX-003: a page may read the connection status to disable its Save button. FR-ACC-002: it
  // may read the values of the environment (core/config) and validate what the user types with
  // the model of its module.
  allow(
    layer('page'),
    {
      element: {
        types: ['presenters', 'views', 'components', 'arguments', 'model'],
        captured: samePage,
      },
    },
    {
      element: {
        types: ['components', 'arguments', 'model'].map(moduleShared),
        captured: sameModule,
      },
    },
    ...[...shared, 'core-connection', 'core-config'].map(layer),
    packages,
  ),
  allow(
    layer(moduleShared('model')),
    {
      element: { type: moduleShared('model'), captured: sameModule },
    },
    layer('shared-model'),
  ),
  moduleSharedLayer('interfaces', ['model'], ['shared-model', 'shared-interfaces']),
  moduleSharedLayer('mappers', ['model', 'interfaces'], ['shared-model']),
  moduleSharedLayer('services', ['interfaces', 'mappers', 'model'], ['shared-model', ...core]),
  moduleSharedLayer('components', ['arguments', 'model'], shared),
  moduleSharedLayer('arguments', ['model'], ['shared-model']),
  // The configuration binds the contracts of every page and of the shared folder of its module.
  allow(
    layer('config'),
    {
      element: {
        types: [
          'config',
          'interfaces',
          'services',
          'use-cases',
          moduleShared('interfaces'),
          moduleShared('services'),
        ],
        captured: sameModule,
      },
    },
    packages,
  ),
  // FR-ACC-003: the routes of a module may protect their pages with the guards of core.
  allow(
    { element: { type: 'module' }, file: { categories: 'routes' } },
    { element: { types: ['page', 'config'], captured: sameModule } },
    layer('core-guards'),
    packages,
  ),
  allow(layer('shared-model'), layer('shared-model')),
  allow(layer('shared-interfaces'), ...sharedBase.map(layer), packages),
  allow(layer('shared'), ...sharedBase.map(layer), packages),
  // ADR-008: each level of atomic design uses only the levels below it; organisms may also
  // use other organisms.
  allow(layer('shared-atoms'), ...sharedBase.map(layer), packages),
  allow(layer('shared-molecules'), ...['shared-atoms', ...sharedBase].map(layer), packages),
  allow(layer('shared-organisms'), ...[...sharedComponents, ...sharedBase].map(layer), packages),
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
  // A test may use any layer of its own module to build test doubles, and packages such as the
  // testing tools of Angular (the test of the routes file has no layer that allows them).
  {
    from: { element: { types: featureTypes }, file: { categories: 'test' } },
    allow: [{ to: { element: { types: featureTypes, captured: sameModule } } }, { to: packages }],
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
    // ADR-008: every component keeps its template and styles in their own files (.html, .scss).
    // Test hosts may declare a short inline template.
    files: ['src/app/**/*.ts'],
    ignores: ['src/**/*.spec.ts'],
    rules: {
      '@angular-eslint/component-max-inline-declarations': [
        'error',
        { template: 0, styles: 0, animations: 0 },
      ],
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
