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

function size(amount) {
  const unit = amount > 1 ? 'bolsas' : 'bolsa';
  const scale = amount > 100 ? 'mayor' : 'detal';
  const sign = amount < 0 ? 'negativo' : 'positivo';
  return `${unit} ${scale} ${sign}`;
}

module.exports = { label, size };
