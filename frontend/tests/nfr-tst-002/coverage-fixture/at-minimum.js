'use strict';

function label(kind) {
  switch (kind) {
    case 'ice':
      return 'Hielo';
    case 'water':
      return 'Agua';
    default:
      return 'Otro';
  }
}

function unit(amount) {
  const plural = amount > 1;
  const name = plural ? 'bolsas' : 'bolsa';
  return name;
}

function uncovered(value) {
  const doubled = value * 2;
  return doubled;
}

module.exports = { label, unit, uncovered };
