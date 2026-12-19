import { TestBed } from '@angular/core/testing';
import { firstValueFrom, Observable, of, Subject, throwError } from 'rxjs';
import { ApiError } from '../../../../../../shared/model/api-error.model';
import { IdempotencyKey } from '../../../../../../shared/model/idempotency-key.model';
import { StorageLocationsService } from '../../interfaces/storage-locations.service.interface';
import { InventoryUnit } from '../../model/inventory-unit.model';
import { StorageLocation } from '../../model/storage-location.model';
import { StorageLocationStatus } from '../../model/storage-location-status.model';
import { CreateStorageLocationUseCase } from './create-storage-location.use-case';

// FR-ORG-002: creates a storage location in the active site with the name without spaces at the
// ends, the unit kg and the capacity as the backend receives it. Each attempt carries an
// idempotency key from SaveAttempt (NFR-DATA-003): a retry of the same data keeps the key.

const created = new StorageLocation(
  'l-1',
  's-1',
  'Congelador 1',
  InventoryUnit.KG,
  '1500.250',
  StorageLocationStatus.ACTIVE,
  0,
);

describe('FR-ORG-002 CreateStorageLocationUseCase', () => {
  let create: jest.Mock<
    Observable<StorageLocation>,
    [string, InventoryUnit, string, IdempotencyKey]
  >;
  let useCase: CreateStorageLocationUseCase;

  beforeEach(() => {
    create = jest.fn().mockReturnValue(of(created));
    TestBed.configureTestingModule({
      providers: [
        CreateStorageLocationUseCase,
        { provide: StorageLocationsService, useValue: { create } },
      ],
    });
    useCase = TestBed.inject(CreateStorageLocationUseCase);
  });

  it('FR-ORG-002 sends the normalized name, the unit and the capacity of the backend', async () => {
    expect(await firstValueFrom(useCase.execute('  Congelador 1 ', '1.500,25'))).toBe(created);

    const [name, unit, capacity, key] = create.mock.calls[0];
    expect([name, unit, capacity]).toEqual(['Congelador 1', InventoryUnit.KG, '1500.25']);
    expect(key).toBeInstanceOf(IdempotencyKey);
  });

  it('FR-ORG-002 keeps the key when the same data is sent again after a failure', async () => {
    create.mockReturnValueOnce(throwError(() => ApiError.network()));
    await firstValueFrom(useCase.execute('Congelador 1', '1500')).catch(() => undefined);

    await firstValueFrom(useCase.execute('Congelador 1', '1.500'));

    expect(create.mock.calls[1][3]).toBe(create.mock.calls[0][3]);
  });

  it('FR-ORG-002 sends a new key for other data', async () => {
    create.mockReturnValueOnce(throwError(() => ApiError.network()));
    await firstValueFrom(useCase.execute('Congelador 1', '1500')).catch(() => undefined);

    await firstValueFrom(useCase.execute('Congelador 1', '1600'));

    expect(create.mock.calls[1][3]).not.toBe(create.mock.calls[0][3]);
  });

  it('FR-ORG-002 sends nothing while the same creation is on its way', () => {
    const answer = new Subject<StorageLocation>();
    create.mockReturnValueOnce(answer);
    useCase.execute('Congelador 1', '1500').subscribe();
    const left = useCase.execute('Congelador 1', '1500').subscribe();

    expect(create).toHaveBeenCalledTimes(1);
    expect(left.closed).toBe(true);
    answer.next(created);
  });

  it('FR-ORG-002 lets the user create again after leaving a creation in progress', () => {
    create.mockReturnValueOnce(new Subject<StorageLocation>());
    useCase.execute('Congelador 1', '1500').subscribe().unsubscribe();

    useCase.execute('Congelador 1', '1500').subscribe();

    expect(create).toHaveBeenCalledTimes(2);
    expect(create.mock.calls[1][3]).toBe(create.mock.calls[0][3]);
  });

  it.each([
    ['an empty name', '', '1500'],
    ['a capacity that is not valid', 'Congelador 1', '0'],
  ])('FR-ORG-002 refuses %s, which the page never sends', (...[, name, capacity]) => {
    expect(() => useCase.execute(name, capacity)).toThrow();
    expect(create).not.toHaveBeenCalled();
  });
});
