import { readFileSync } from 'node:fs';
import { join } from 'node:path';
import { parse } from 'yaml';
import { Money } from '../../app/shared/model/money.model';

// NFR-DATA-001: the frontend sends amounts in the format of the Money schema of the OpenAPI
// contract, and follows the rounding policy that the schema documents.

const contractPath = join(__dirname, '..', '..', '..', '..', 'docs', 'openapi', 'hielos-gm.yaml');

interface MoneySchema {
  type: string;
  pattern: string;
  examples: string[];
  description: string;
}

function moneySchema(): MoneySchema {
  const contract = parse(readFileSync(contractPath, 'utf8')) as {
    components: { schemas: { Money: MoneySchema } };
  };
  return contract.components.schemas.Money;
}

describe('NFR-DATA-001 Money follows the OpenAPI Money schema', () => {
  it('NFR-DATA-001 writes every amount in the pattern of the schema', () => {
    const schema = moneySchema();
    const pattern = new RegExp(schema.pattern);
    const samples = [
      Money.zero,
      Money.parse('12500.00'),
      Money.parse('37000.00').dividedBy(3n),
      Money.parse('-1500.50'),
      Money.parse('-0.49').roundToPeso(),
      Money.parse('999999999999999999999.99'),
    ];

    expect(schema.type).toBe('string');
    for (const sample of samples) {
      expect(sample.toApi()).toMatch(pattern);
    }
    for (const invalid of ['12.5', '12', '12.345', '1e3', '12,50']) {
      expect(invalid).not.toMatch(pattern);
    }
  });

  it('NFR-DATA-001 reads and writes back the examples of the schema', () => {
    for (const example of moneySchema().examples) {
      expect(Money.parse(example).toApi()).toBe(example);
    }
  });

  it('NFR-DATA-001 applies the HALF_UP policy that the schema documents', () => {
    const description = moneySchema().description;

    expect(description).toContain('HALF_UP');
    expect(description).toContain('12333.50 → 12334.00');
    expect(Money.parse('12333.50').roundToPeso().toApi()).toBe('12334.00');
    expect(description).toContain('37000.00 / 3 = 12333.33');
    expect(Money.parse('37000.00').dividedBy(3n).toApi()).toBe('12333.33');
  });
});
