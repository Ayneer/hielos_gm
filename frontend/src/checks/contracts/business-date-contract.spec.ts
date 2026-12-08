import { readFileSync } from 'node:fs';
import { join } from 'node:path';
import { parse } from 'yaml';
import {
  businessDateOf,
  startOfBusinessDay,
  toApiInstant,
} from '../../app/shared/helpers/business-date.helper';

// NFR-DATA-005: the frontend sends business dates and instants in the formats of the BusinessDate
// and Instant schemas of the OpenAPI contract.

const contractPath = join(__dirname, '..', '..', '..', '..', 'docs', 'openapi', 'hielos-gm.yaml');

interface DateSchema {
  type: string;
  format: string;
  pattern: string;
  examples: string[];
  description: string;
}

function schema(name: 'BusinessDate' | 'Instant'): DateSchema {
  const contract = parse(readFileSync(contractPath, 'utf8')) as {
    components: { schemas: Record<string, DateSchema> };
  };
  return contract.components.schemas[name];
}

const samples = [
  '2026-12-08T04:59:59.999Z',
  '2026-12-08T05:00:00Z',
  '2027-01-01T04:59:00.250Z',
].map((instant) => new Date(instant));

describe('NFR-DATA-005 business dates follow the OpenAPI BusinessDate and Instant schemas', () => {
  it('NFR-DATA-005 writes every business date in the pattern of the BusinessDate schema', () => {
    const businessDate = schema('BusinessDate');
    const pattern = new RegExp(businessDate.pattern);

    expect(businessDate.type).toBe('string');
    expect(businessDate.format).toBe('date');
    expect(businessDate.description).toContain('America/Bogota');
    for (const sample of samples) {
      expect(businessDateOf(sample)).toMatch(pattern);
    }
    for (const example of businessDate.examples) {
      expect(businessDateOf(startOfBusinessDay(example))).toBe(example);
    }
  });

  it('NFR-DATA-005 writes every instant in the pattern of the Instant schema, with an offset', () => {
    const instant = schema('Instant');
    const pattern = new RegExp(instant.pattern);

    expect(instant.type).toBe('string');
    expect(instant.format).toBe('date-time');
    expect(instant.description).toContain('-05:00');
    for (const sample of samples) {
      expect(toApiInstant(sample)).toMatch(pattern);
    }
    for (const example of instant.examples) {
      expect(toApiInstant(new Date(example))).toBe(example);
    }
    for (const invalid of ['2026-12-07T23:59:59', '2026-12-07', '2026-12-07T23:59-05:00']) {
      expect(invalid).not.toMatch(pattern);
    }
  });
});
