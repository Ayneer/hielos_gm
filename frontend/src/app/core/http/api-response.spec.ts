import { firstValueFrom, of } from 'rxjs';
import { ApiResponse, unwrapData } from './api-response';

describe('FR-ACC-001 ApiResponse', () => {
  it('FR-ACC-001 unwraps a single resource from data as an object (ADR-010)', async () => {
    const response: ApiResponse<{ id: string }> = { data: { id: 'sale-1' } };

    await expect(firstValueFrom(of(response).pipe(unwrapData()))).resolves.toEqual({
      id: 'sale-1',
    });
  });

  it('FR-ACC-001 unwraps a collection from data as an array (ADR-010)', async () => {
    const response: ApiResponse<string[]> = { data: ['first', 'second'] };

    await expect(firstValueFrom(of(response).pipe(unwrapData()))).resolves.toEqual([
      'first',
      'second',
    ]);
  });
});
