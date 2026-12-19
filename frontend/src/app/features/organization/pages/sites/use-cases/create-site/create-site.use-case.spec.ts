import { TestBed } from '@angular/core/testing';
import { firstValueFrom, isObservable, Observable, of, Subject, throwError } from 'rxjs';
import { ApiError } from '../../../../../../shared/model/api-error.model';
import { IdempotencyKey } from '../../../../../../shared/model/idempotency-key.model';
import { SitesService } from '../../interfaces/sites.service.interface';
import { Site } from '../../model/site.model';
import { SiteStatus } from '../../model/site-status.model';
import { CreateSiteUseCase } from './create-site.use-case';

// FR-ORG-003: creates a site with the name without spaces at the ends. Each attempt carries an
// idempotency key (NFR-DATA-003): a retry of the same name after a failure keeps it, so a request
// that reached the backend twice creates one site; another name or a new site gets a new one.

const created = new Site('s-1', 'Sede principal', SiteStatus.ACTIVE, 0);

describe('FR-ORG-003 CreateSiteUseCase', () => {
  let create: jest.Mock<Observable<Site>, [string, IdempotencyKey]>;
  let useCase: CreateSiteUseCase;

  beforeEach(() => {
    create = jest.fn().mockReturnValue(of(created));
    TestBed.configureTestingModule({
      providers: [{ provide: SitesService, useValue: { create } }, CreateSiteUseCase],
    });
    useCase = TestBed.inject(CreateSiteUseCase);
  });

  function keyOfCall(index: number): IdempotencyKey {
    return create.mock.calls[index][1];
  }

  it('FR-ORG-003 creates the site with the name without spaces at the ends', async () => {
    expect(await firstValueFrom(useCase.execute('  Sede principal '))).toBe(created);
    expect(create).toHaveBeenCalledWith('Sede principal', expect.any(IdempotencyKey));
  });

  it.each([
    ['an empty name', '  '],
    ['a name of 101 characters', 'a'.repeat(101)],
  ])('FR-ORG-003 refuses %s before calling the backend', (...[, name]) => {
    expect(() => useCase.execute(name)).toThrow('The name of a site has from 1 to 100 characters.');
    expect(create).not.toHaveBeenCalled();
  });

  it('NFR-DATA-003 keeps the key when the same name is retried after a failure', async () => {
    create.mockReturnValueOnce(throwError(() => ApiError.network()));

    await expect(firstValueFrom(useCase.execute('Sede principal'))).rejects.toBeInstanceOf(
      ApiError,
    );
    await firstValueFrom(useCase.execute(' Sede principal'));

    expect(keyOfCall(1).equals(keyOfCall(0))).toBe(true);
  });

  it('NFR-DATA-003 uses a new key for another name or after a success', async () => {
    create.mockReturnValueOnce(throwError(() => ApiError.network()));

    await expect(firstValueFrom(useCase.execute('Sede principal'))).rejects.toBeInstanceOf(
      ApiError,
    );
    await firstValueFrom(useCase.execute('Sede norte'));
    await firstValueFrom(useCase.execute('Sede norte'));

    expect(keyOfCall(1).equals(keyOfCall(0))).toBe(false);
    expect(keyOfCall(2).equals(keyOfCall(1))).toBe(false);
  });

  it('NFR-DATA-003 sends nothing while a creation is in progress', () => {
    const answer = new Subject<Site>();
    create.mockReturnValueOnce(answer);

    useCase.execute('Sede principal').subscribe();
    const second = useCase.execute('Sede principal');

    expect(isObservable(second)).toBe(true);
    let completed = false;
    second.subscribe({ complete: () => (completed = true) });
    expect(completed).toBe(true);
    expect(create).toHaveBeenCalledTimes(1);
  });

  it('NFR-DATA-003 keeps the key of an attempt that was cancelled', async () => {
    create.mockReturnValueOnce(new Subject<Site>());

    useCase.execute('Sede principal').subscribe().unsubscribe();
    await firstValueFrom(useCase.execute('Sede principal'));

    expect(create).toHaveBeenCalledTimes(2);
    expect(keyOfCall(1).equals(keyOfCall(0))).toBe(true);
  });
});
