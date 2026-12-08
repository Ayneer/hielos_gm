import { Money } from '../model/money.model';

// NFR-DATA-001: shows an amount in Colombian format ("$12.333,33", "$12.500", "-$1.500") from
// the exact text of the amount, without recalculating it in floating point.

/** Splits the whole pesos in groups of three digits separated by dots. */
function groupThousands(pesos: string): string {
  return pesos.replace(/\B(?=(\d{3})+$)/g, '.');
}

export function formatCop(money: Money): string {
  const text = money.toApi();
  const negative = text.startsWith('-');
  const [pesos, cents] = (negative ? text.slice(1) : text).split('.');
  const decimals = cents === '00' ? '' : `,${cents}`;
  return `${negative ? '-' : ''}$${groupThousands(pesos)}${decimals}`;
}
