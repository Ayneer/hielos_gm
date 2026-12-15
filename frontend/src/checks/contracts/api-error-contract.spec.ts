import { readFileSync } from 'node:fs';
import { join } from 'node:path';
import { parse } from 'yaml';
import { ApiErrorDto } from '../../app/shared/interfaces/api-error.dto';
import { ApiErrorCode } from '../../app/shared/model/api-error-code.model';
import { ApiError } from '../../app/shared/model/api-error.model';

// NFR-UX-001: the frontend knows every error code of the ErrorCode schema of the OpenAPI contract,
// plus its own codes for a request without a usable answer, and reads the fields of the Problem
// schema, whose detail is the Spanish text that the screens show (ADR-005).

const CLIENT_CODES: string[] = [ApiErrorCode.NETWORK_ERROR, ApiErrorCode.UNKNOWN_ERROR];

const contractPath = join(__dirname, '..', '..', '..', '..', 'docs', 'openapi', 'hielos-gm.yaml');

interface Schemas {
  ErrorCode: { enum: string[] };
  Problem: { required: string[] };
}

function schemas(): Schemas {
  const contract = parse(readFileSync(contractPath, 'utf8')) as {
    components: { schemas: Schemas };
  };
  return contract.components.schemas;
}

describe('NFR-UX-001 the API errors follow the OpenAPI Problem and ErrorCode schemas', () => {
  it('NFR-UX-001 knows exactly the error codes of the contract, plus its own two', () => {
    const codes = Object.values(ApiErrorCode);

    expect(codes.filter((code) => !CLIENT_CODES.includes(code))).toEqual(schemas().ErrorCode.enum);
    expect(codes.filter((code) => CLIENT_CODES.includes(code))).toEqual(CLIENT_CODES);
  });

  it('NFR-UX-001 reads the fields that the Problem schema requires', () => {
    const sample: Required<ApiErrorDto> = {
      type: 'about:blank',
      title: 'Solicitud inválida',
      status: 400,
      detail: 'Texto.',
      instance: '/api/v1/sales',
      code: 'INVALID_REQUEST',
    };

    expect(Object.keys(sample).sort()).toEqual([...schemas().Problem.required].sort());
  });

  it('NFR-UX-001 shows the detail of the Problem schema as the message of each contract code', () => {
    for (const code of schemas().ErrorCode.enum) {
      const error = ApiError.fromProblem(code, 'Texto en español del servidor.');

      expect({ code: error.code, message: error.message }).toEqual({
        code,
        message: 'Texto en español del servidor.',
      });
    }
  });
});
