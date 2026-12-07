'use strict';

const { label, unit } = require('./at-minimum.js');

test('leaves one function and one branch without tests', () => {
  expect(label('ice')).toBe('Hielo');
  expect(label('water')).toBe('Agua');
  expect(label('other')).toBe('Otro');
  expect(unit(2)).toBe('bolsas');
});
