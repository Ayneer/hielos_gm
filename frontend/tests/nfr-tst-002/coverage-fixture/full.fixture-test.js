'use strict';

const { unit } = require('./full.js');

test('covers both branches', () => {
  expect(unit(1)).toBe('bolsa');
  expect(unit(2)).toBe('bolsas');
});
