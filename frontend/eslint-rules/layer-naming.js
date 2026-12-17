'use strict';

// Checks folder, file and declaration names against a table of layers (ADR-001, section 2).
//
// Folder patterns are relative to the source root and use `*` for any single folder name, for
// example `features/*/services`; an empty pattern is the source root itself. File and function
// patterns also accept `*`, plus `{module}` and `{Module}` for the folder matched by the first
// `*` in kebab-case or PascalCase. The rule holds no folder list of its own: the table lives in
// eslint.config.js, so the layers can change without touching this file.
//
// A layer with `ownFolder` keeps each file in a folder named after it, for example
// `pages/sale-list/sale-list.page.ts`, beside its template, styles and test (ADR-008).
//
// A closed folder lists the child folders and the files allowed directly in it; `*` in its
// folders allows any child folder, such as one folder per page.

const SPEC_FILE = /\.spec(\.[^.]+)$/;

function splitPattern(pattern) {
  return pattern === '' ? [] : pattern.split('/');
}

// Returns the folder names matched by each `*`, or null when the folders do not start with the
// pattern.
function matchFolders(folders, pattern) {
  const expected = splitPattern(pattern);
  if (expected.length > folders.length) {
    return null;
  }
  const captures = [];
  for (const [index, name] of expected.entries()) {
    if (name === '*') {
      captures.push(folders[index]);
    } else if (name !== folders[index]) {
      return null;
    }
  }
  return captures;
}

function pascalCase(kebabCase) {
  return kebabCase
    .split('-')
    .map((word) => word.charAt(0).toUpperCase() + word.slice(1))
    .join('');
}

function fillPlaceholders(pattern, captures) {
  const module = String(captures[0]);
  return pattern.replaceAll('{module}', module).replaceAll('{Module}', pascalCase(module));
}

function namePattern(pattern, captures) {
  const escaped = fillPlaceholders(pattern, captures)
    .split('*')
    .map((part) => part.replace(/[.+?^${}()|[\]\\]/g, '\\$&'));
  return new RegExp(`^${escaped.join('[^/]*')}$`);
}

function describeFolder(sourceRoot, folder) {
  return [sourceRoot, folder].filter((part) => part !== '').join('/');
}

function closedFolderProblem(sourceRoot, closed, folders, fileName) {
  const captures = matchFolders(folders, closed.folder);
  if (captures === null) {
    return null;
  }
  const folder = describeFolder(sourceRoot, closed.folder);
  const child = folders[splitPattern(closed.folder).length];
  if (child === undefined) {
    const allowed = closed.files.some((file) => namePattern(file, captures).test(fileName));
    return allowed
      ? null
      : {
          messageId: 'unexpectedFile',
          data: { file: fileName, folder, allowed: closed.files.join(', ') || 'none' },
        };
  }
  return closed.folders.includes('*') || closed.folders.includes(child)
    ? null
    : {
        messageId: 'unknownFolder',
        data: { folder: child, parent: folder, allowed: closed.folders.join(', ') },
      };
}

const layerSchema = {
  type: 'object',
  properties: {
    folder: { type: 'string' },
    file: { type: 'string' },
    classSuffix: { type: 'string' },
    typeSuffix: { type: 'string' },
    exportedFunction: { type: 'string' },
    ownFolder: { type: 'boolean' },
  },
  required: ['folder', 'file'],
  additionalProperties: false,
};

const closedFolderSchema = {
  type: 'object',
  properties: {
    folder: { type: 'string' },
    folders: { type: 'array', items: { type: 'string' } },
    files: { type: 'array', items: { type: 'string' } },
  },
  required: ['folder', 'folders', 'files'],
  additionalProperties: false,
};

module.exports = {
  meta: {
    type: 'problem',
    docs: { description: 'Enforce folder, file and declaration names for each layer (ADR-001).' },
    schema: [
      {
        type: 'object',
        properties: {
          sourceRoot: { type: 'string' },
          layers: { type: 'array', items: layerSchema },
          closedFolders: { type: 'array', items: closedFolderSchema },
        },
        additionalProperties: false,
      },
    ],
    defaultOptions: [{ sourceRoot: 'src/app', layers: [], closedFolders: [] }],
    messages: {
      unknownFolder:
        "Folder '{{folder}}' is not allowed in '{{parent}}'. Allowed folders: {{allowed}}.",
      unexpectedFile:
        "File '{{file}}' is not allowed directly in '{{folder}}'. Allowed files: {{allowed}}.",
      fileName: "File '{{file}}' in '{{folder}}' must be named {{allowed}}.",
      nameSuffix: "'{{name}}' in '{{folder}}' must end with '{{suffix}}'.",
      functionName: "Exported function '{{name}}' in '{{folder}}' must be named '{{expected}}'.",
      ownFolder:
        "File '{{file}}' must be in its own folder '{{expected}}', with its template and test.",
    },
  },

  create(context) {
    const [{ sourceRoot, layers, closedFolders }] = context.options;
    const path = context.filename.replace(/\\/g, '/');
    const marker = `/${sourceRoot}/`;
    const start = path.lastIndexOf(marker);
    if (start === -1) {
      return {};
    }
    const folders = path.slice(start + marker.length).split('/');
    const fileName = folders.pop();
    const isSpec = SPEC_FILE.test(fileName);
    const baseName = fileName.replace(SPEC_FILE, '$1');
    const candidates = layers
      .map((entry) => ({ entry, captures: matchFolders(folders, entry.folder) }))
      .filter((candidate) => candidate.captures !== null);
    const layer = candidates.find(({ entry, captures }) =>
      namePattern(entry.file, captures).test(baseName),
    );

    const visitors = {
      Program(node) {
        for (const closed of closedFolders) {
          const problem = closedFolderProblem(sourceRoot, closed, folders, baseName);
          if (problem) {
            context.report({ node, ...problem });
          }
        }
        if (layer?.entry.ownFolder) {
          // ADR-008: a page, component, presenter or layout lives in a folder with its own name.
          const expected = baseName.split('.')[0];
          if (folders[folders.length - 1] !== expected) {
            context.report({ node, messageId: 'ownFolder', data: { file: baseName, expected } });
          }
        }
        if (candidates.length > 0 && layer === undefined) {
          const allowed = candidates.map(({ entry }) => `'${entry.file}'`).join(' or ');
          const folder = describeFolder(sourceRoot, candidates[0].entry.folder);
          context.report({
            node,
            messageId: 'fileName',
            data: { file: baseName, folder, allowed },
          });
        }
      },
    };
    if (layer === undefined || isSpec) {
      return visitors;
    }

    const { entry, captures } = layer;
    const folder = describeFolder(sourceRoot, entry.folder);
    function checkSuffix(node, suffix) {
      const name = node.id ? node.id.name : '(anonymous)';
      if (suffix !== undefined && !name.endsWith(suffix)) {
        context.report({ node, messageId: 'nameSuffix', data: { name, folder, suffix } });
      }
    }
    function checkFunction(node) {
      if (entry.exportedFunction === undefined) {
        return;
      }
      const name = node.id ? node.id.name : '(anonymous)';
      if (!namePattern(entry.exportedFunction, captures).test(name)) {
        const expected = fillPlaceholders(entry.exportedFunction, captures);
        context.report({ node, messageId: 'functionName', data: { name, folder, expected } });
      }
    }

    return {
      ...visitors,
      ClassDeclaration: (node) => checkSuffix(node, entry.classSuffix),
      TSInterfaceDeclaration: (node) => checkSuffix(node, entry.typeSuffix),
      TSTypeAliasDeclaration: (node) => checkSuffix(node, entry.typeSuffix),
      'ExportNamedDeclaration > FunctionDeclaration': checkFunction,
      'ExportDefaultDeclaration > FunctionDeclaration': checkFunction,
    };
  },
};
