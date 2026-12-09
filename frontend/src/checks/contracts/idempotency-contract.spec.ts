import { readFileSync } from 'node:fs';
import { join } from 'node:path';
import { parse } from 'yaml';
import { IDEMPOTENCY_KEY_HEADER } from '../../app/core/interceptors/idempotency.interceptor';
import { IdempotencyKey } from '../../app/shared/model/idempotency-key.model';

// NFR-DATA-003: the frontend sends the Idempotency-Key header that the IdempotencyKey parameter
// of the OpenAPI contract describes, with a UUID that the backend accepts.

const contractPath = join(__dirname, '..', '..', '..', '..', 'docs', 'openapi', 'hielos-gm.yaml');

// RFC 9562 text form, the one that the format uuid of OpenAPI and java.util.UUID accept.
const UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

interface IdempotencyKeyParameter {
  name: string;
  in: string;
  required: boolean;
  schema: { type: string; format: string };
  examples: Record<string, { value: string }>;
  description: string;
}

function idempotencyKeyParameter(): IdempotencyKeyParameter {
  const contract = parse(readFileSync(contractPath, 'utf8')) as {
    components: { parameters: { IdempotencyKey: IdempotencyKeyParameter } };
  };
  return contract.components.parameters.IdempotencyKey;
}

describe('NFR-DATA-003 the idempotency key follows the OpenAPI IdempotencyKey parameter', () => {
  it('NFR-DATA-003 uses the header name and location of the contract', () => {
    const parameter = idempotencyKeyParameter();

    expect(parameter.name).toBe(IDEMPOTENCY_KEY_HEADER);
    expect(parameter.in).toBe('header');
    expect(parameter.required).toBe(true);
  });

  it('NFR-DATA-003 generates keys in the UUID format of the contract', () => {
    const schema = idempotencyKeyParameter().schema;

    expect(schema).toEqual({ type: 'string', format: 'uuid' });
    for (let sample = 0; sample < 100; sample++) {
      expect(IdempotencyKey.generate().value).toMatch(UUID);
    }
  });

  it('NFR-DATA-003 writes keys like the examples of the contract', () => {
    const examples = Object.values(idempotencyKeyParameter().examples);
    const key = IdempotencyKey.generate().value;

    expect(examples.length).toBeGreaterThan(0);
    for (const example of examples) {
      expect(example.value).toMatch(UUID);
      expect(example.value).toBe(example.value.toLowerCase());
    }
    expect(key).toBe(key.toLowerCase());
  });
});
