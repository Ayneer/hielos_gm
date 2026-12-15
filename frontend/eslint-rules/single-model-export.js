'use strict';

// A model file holds one thing: a single exported class or enum, and nothing else at the top of
// the file besides imports (ADR-001, section 2). Types, constants and functions that the class
// needs live inside it as private static members; another public concept gets its own file.

const ALLOWED_DECLARATIONS = new Set(['ClassDeclaration', 'TSEnumDeclaration']);

function isSingleDeclaration(statement) {
  return (
    statement.type === 'ExportNamedDeclaration' &&
    statement.declaration !== null &&
    statement.declaration !== undefined &&
    ALLOWED_DECLARATIONS.has(statement.declaration.type)
  );
}

module.exports = {
  meta: {
    type: 'problem',
    docs: { description: 'A model file exports one class or enum and nothing else (ADR-001).' },
    schema: [],
    messages: {
      missingExport: 'A model file must export one class or enum.',
      extraExport:
        "A model file exports only one class or enum; move '{{name}}' to its own model file.",
      looseStatement:
        'A model file holds only imports and one exported class or enum; move this code inside ' +
        'the class as a private static member, or to its own model file.',
    },
  },

  create(context) {
    return {
      Program(node) {
        let exported = 0;
        for (const statement of node.body) {
          if (statement.type === 'ImportDeclaration') {
            continue;
          }
          if (!isSingleDeclaration(statement)) {
            context.report({ node: statement, messageId: 'looseStatement' });
            continue;
          }
          exported += 1;
          if (exported > 1) {
            const name = statement.declaration.id.name;
            context.report({ node: statement, messageId: 'extraExport', data: { name } });
          }
        }
        if (exported === 0) {
          context.report({ node, messageId: 'missingExport' });
        }
      },
    };
  },
};
