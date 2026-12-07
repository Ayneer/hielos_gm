'use strict';

const { label, size } = require('./branches-below.js');

test('covers every switch case and only one side of two conditions', () => {
  expect(label('ice')).toBe('Hielo');
  expect(label('water')).toBe('Agua');
  expect(label('other')).toBe('Otro');
  expect(size(1)).toBe('bolsa detal positivo');
  expect(size(2)).toBe('bolsas detal positivo');
});
