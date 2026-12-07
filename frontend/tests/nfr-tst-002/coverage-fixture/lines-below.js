'use strict';

function covered(value) {
  const first = value + 1;
  const second = first * 2;
  const third = second - 3;
  const fourth = third / 2;
  const fifth = fourth + 4;
  const sixth = fifth * 3;
  const seventh = sixth - 1;
  return seventh;
}

function uncovered(value) {
  const first = value - 1;
  const second = first * 5;
  return second;
}

module.exports = { covered, uncovered };
