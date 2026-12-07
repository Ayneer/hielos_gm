'use strict';

const { covered } = require('./lines-below.js');

test('runs only the covered function', () => {
  expect(covered(1)).toBe(17);
});
