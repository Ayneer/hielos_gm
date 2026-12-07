// @ts-check
'use strict';

const { defineConfig, globalIgnores } = require('eslint/config');
const angular = require('angular-eslint');
const tseslint = require('typescript-eslint');
const prettier = require('eslint-config-prettier');
const layerNaming = require('./eslint-rules/layer-naming.js');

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
    files: ['src/app/**/*.ts'],
    plugins: { local: { rules: { 'layer-naming': layerNaming } } },
    rules: { 'local/layer-naming': ['error', layerTable] },
  },
  {
    files: ['**/*.html'],
    extends: [angular.configs.templateRecommended, angular.configs.templateAccessibility],
  },
  {
    files: ['**/*.js'],
    languageOptions: {
      sourceType: 'commonjs',
      globals: { module: 'writable', require: 'readonly' },
    },
    rules: { 'no-undef': 'error', 'no-unused-vars': 'error' },
  },
]);
