import { TestBed } from '@angular/core/testing';
import { BehaviorSubject, of, Subject, throwError } from 'rxjs';
import { ApiError } from '../../../../../../shared/model/api-error.model';
import { ApiErrorCode } from '../../../../../../shared/model/api-error-code.model';
import { VisibleSite } from '../../../../../../shared/model/visible-site.model';
import { StorageLocationsView } from '../../interfaces/storage-locations.view';
import { InventoryUnit } from '../../model/inventory-unit.model';
import { StorageLocation } from '../../model/storage-location.model';
import { StorageLocationStatus } from '../../model/storage-location-status.model';
import { CreateStorageLocationUseCase } from '../../use-cases/create-storage-location/create-storage-location.use-case';
import { FollowActiveSiteUseCase } from '../../use-cases/follow-active-site/follow-active-site.use-case';
import { ListStorageLocationsUseCase } from '../../use-cases/list-storage-locations/list-storage-locations.use-case';
import { UpdateStorageLocationUseCase } from '../../use-cases/update-storage-location/update-storage-location.use-case';
import { StorageLocationsPresenter } from './storage-locations.presenter';

// FR-ORG-002: the presenter follows the active site of the tab and reads the storage locations of
// each site it changes to; what was on its way for the site before is dropped. It creates and
// edits with what the page already validated, decides by the code of the error (ADR-005) and
// reads the list again after each change. When the backend no longer finds the active site, it
// reads the session again so the selector keeps only the sites that the user sees.

const north = new VisibleSite('s-1', 'Sede norte');
const south = new VisibleSite('s-2', 'Sede sur');

function location(id: string, siteId: string, name: string, version = 0): StorageLocation {
  return new StorageLocation(
    id,
    siteId,
    name,
    InventoryUnit.KG,
    '204.500',
    StorageLocationStatus.ACTIVE,
    version,
  );
}

const freezer = location('l-1', 's-1', 'Congelador 1');
const coldRoom = location('l-2', 's-2', 'Cámara sur');

function error(code: ApiErrorCode, message: string): ApiError {
  return ApiError.fromProblem(code, message);
}

function viewDouble(): jest.Mocked<StorageLocationsView> {
  return {
    showActiveSite: jest.fn(),
    showLoading: jest.fn(),
    showStorageLocations: jest.fn(),
    showLoadError: jest.fn(),
    showCreating: jest.fn(),
    showCreated: jest.fn(),
    showCreateNameRejected: jest.fn(),
    showCreateCapacityRejected: jest.fn(),
    showCreateError: jest.fn(),
    showUpdating: jest.fn(),
    showUpdated: jest.fn(),
    showUpdateNameRejected: jest.fn(),
    showUpdateCapacityRejected: jest.fn(),
    showUpdateOutdated: jest.fn(),
    showUpdateError: jest.fn(),
  };
}

describe('FR-ORG-002 StorageLocationsPresenter', () => {
  let activeSite: BehaviorSubject<VisibleSite | null>;
  let refresh: jest.Mock;
  let list: jest.Mock;
  let create: jest.Mock;
  let update: jest.Mock;
  let view: jest.Mocked<StorageLocationsView>;
  let presenter: StorageLocationsPresenter;

  beforeEach(() => {
    activeSite = new BehaviorSubject<VisibleSite | null>(north);
    refresh = jest.fn().mockReturnValue(of(undefined));
    list = jest.fn().mockReturnValue(of([freezer]));
    create = jest.fn().mockReturnValue(of(freezer));
    update = jest.fn().mockReturnValue(of(freezer));
    TestBed.configureTestingModule({
      providers: [
        {
          provide: FollowActiveSiteUseCase,
          useValue: { execute: () => activeSite, refresh },
        },
        { provide: ListStorageLocationsUseCase, useValue: { execute: list } },
        { provide: CreateStorageLocationUseCase, useValue: { execute: create } },
        { provide: UpdateStorageLocationUseCase, useValue: { execute: update } },
      ],
    });
    view = viewDouble();
    presenter = TestBed.runInInjectionContext(() => new StorageLocationsPresenter(view));
  });

  describe('FR-ORG-002 following the active site', () => {
    it('FR-ORG-002 shows the active site and its storage locations', () => {
      presenter.start();

      expect(view.showActiveSite).toHaveBeenCalledWith(north);
      expect(view.showLoading.mock.calls).toEqual([[true], [false]]);
      expect(view.showStorageLocations).toHaveBeenCalledWith([freezer]);
    });

    it('FR-ORG-002 reads the storage locations of the new site when the site changes', () => {
      presenter.start();
      list.mockReturnValue(of([coldRoom]));

      activeSite.next(south);

      expect(view.showActiveSite).toHaveBeenLastCalledWith(south);
      expect(view.showStorageLocations).toHaveBeenLastCalledWith([coldRoom]);
      expect(list).toHaveBeenCalledTimes(2);
    });

    it('FR-ORG-002 drops the list of the site before when the site changes while reading it', () => {
      const late = new Subject<readonly StorageLocation[]>();
      list.mockReturnValueOnce(late).mockReturnValue(of([coldRoom]));
      presenter.start();

      activeSite.next(south);
      late.next([freezer]);

      expect(late.observed).toBe(false);
      expect(view.showStorageLocations.mock.calls).toEqual([[[coldRoom]]]);
    });

    it('FR-ORG-002 reads nothing when the user sees no site', () => {
      activeSite.next(null);

      presenter.start();

      expect(view.showActiveSite).toHaveBeenCalledWith(null);
      expect(view.showLoading).toHaveBeenCalledWith(false);
      expect(list).not.toHaveBeenCalled();
    });

    it('FR-ORG-002 stops following the site when the page closes', () => {
      const late = new Subject<readonly StorageLocation[]>();
      list.mockReturnValue(late);
      presenter.start();

      TestBed.resetTestingModule();

      expect(activeSite.observed).toBe(false);
      expect(late.observed).toBe(false);
    });
  });

  describe('FR-ORG-002 reading the list', () => {
    it('FR-ORG-002 shows why the list could not be read', () => {
      list.mockReturnValue(throwError(() => ApiError.network()));

      presenter.start();

      expect(view.showLoading).toHaveBeenLastCalledWith(false);
      expect(view.showLoadError).toHaveBeenCalledWith(ApiError.network().message);
      expect(refresh).not.toHaveBeenCalled();
    });

    it('FR-ORG-002 shows the generic message when the failure is not an answer of the API', () => {
      list.mockReturnValue(throwError(() => new Error('boom')));

      presenter.start();

      expect(view.showLoadError).toHaveBeenCalledWith(ApiError.unknown().message);
    });

    it('FR-ORG-002 reads the sites again when the backend no longer finds the active site', () => {
      list.mockReturnValue(
        throwError(() => error(ApiErrorCode.RESOURCE_NOT_FOUND, 'No encontramos lo que buscas.')),
      );

      presenter.start();

      expect(view.showLoadError).toHaveBeenCalledWith('No encontramos lo que buscas.');
      expect(refresh).toHaveBeenCalledTimes(1);
    });

    it('FR-ORG-002 keeps the message when the sites could not be read again', () => {
      refresh.mockReturnValue(throwError(() => ApiError.network()));
      list.mockReturnValue(
        throwError(() => error(ApiErrorCode.RESOURCE_NOT_FOUND, 'No encontramos lo que buscas.')),
      );

      expect(() => presenter.start()).not.toThrow();
      expect(view.showLoadError).toHaveBeenCalledTimes(1);
    });

    it('FR-ORG-002 reads the list again when asked', () => {
      presenter.start();

      presenter.load();

      expect(list).toHaveBeenCalledTimes(2);
    });
  });

  describe('FR-ORG-002 creating', () => {
    beforeEach(() => presenter.start());

    it('FR-ORG-002 creates the storage location, says so and reads the list again', () => {
      presenter.create('Congelador 1', '204,5');

      expect(create).toHaveBeenCalledWith('Congelador 1', '204,5');
      expect(view.showCreating.mock.calls).toEqual([[true], [false]]);
      expect(view.showCreated).toHaveBeenCalledWith(freezer);
      expect(list).toHaveBeenCalledTimes(2);
    });

    it.each([
      [ApiErrorCode.STORAGE_LOCATION_NAME_INVALID, 'showCreateNameRejected'],
      [ApiErrorCode.STORAGE_CAPACITY_INVALID, 'showCreateCapacityRejected'],
      [ApiErrorCode.STORAGE_UNIT_INVALID, 'showCreateError'],
      [ApiErrorCode.ACCESS_DENIED, 'showCreateError'],
      [ApiErrorCode.ACTIVE_SITE_REQUIRED, 'showCreateError'],
    ] as const)('FR-ORG-002 shows %s with %s', (...[code, method]) => {
      create.mockReturnValue(throwError(() => error(code, 'Mensaje del backend.')));

      presenter.create('Congelador 1', '204,5');

      expect(view.showCreating).toHaveBeenLastCalledWith(false);
      expect(view[method]).toHaveBeenCalledWith('Mensaje del backend.');
      expect(view.showCreated).not.toHaveBeenCalled();
      expect(refresh).not.toHaveBeenCalled();
    });

    it('FR-ORG-002 reads the sites again when the active site no longer exists', () => {
      create.mockReturnValue(
        throwError(() => error(ApiErrorCode.RESOURCE_NOT_FOUND, 'No encontramos lo que buscas.')),
      );

      presenter.create('Congelador 1', '204,5');

      expect(view.showCreateError).toHaveBeenCalledWith('No encontramos lo que buscas.');
      expect(refresh).toHaveBeenCalledTimes(1);
    });

    it('FR-ORG-002 shows the generic message when the failure is not an answer of the API', () => {
      create.mockReturnValue(throwError(() => 'boom'));

      presenter.create('Congelador 1', '204,5');

      expect(view.showCreateError).toHaveBeenCalledWith(ApiError.unknown().message);
    });
  });

  describe('FR-ORG-002 editing', () => {
    beforeEach(() => presenter.start());

    it('FR-ORG-002 saves the change, says so and reads the list again', () => {
      const saved = location('l-1', 's-1', 'Congelador A', 1);
      update.mockReturnValue(of(saved));

      presenter.update(freezer, 'Congelador A', '300');

      expect(update).toHaveBeenCalledWith(freezer, 'Congelador A', '300');
      expect(view.showUpdating.mock.calls).toEqual([[true], [false]]);
      expect(view.showUpdated).toHaveBeenCalledWith(saved);
      expect(list).toHaveBeenCalledTimes(2);
    });

    it.each([
      [ApiErrorCode.STORAGE_LOCATION_NAME_INVALID, 'showUpdateNameRejected'],
      [ApiErrorCode.STORAGE_CAPACITY_INVALID, 'showUpdateCapacityRejected'],
      [ApiErrorCode.ACCESS_DENIED, 'showUpdateError'],
    ] as const)('FR-ORG-002 shows %s with %s and keeps the edit', (...[code, method]) => {
      update.mockReturnValue(throwError(() => error(code, 'Mensaje del backend.')));

      presenter.update(freezer, 'Congelador A', '300');

      expect(view.showUpdating).toHaveBeenLastCalledWith(false);
      expect(view[method]).toHaveBeenCalledWith('Mensaje del backend.');
      expect(list).toHaveBeenCalledTimes(1);
    });

    it.each([ApiErrorCode.CONCURRENT_MODIFICATION, ApiErrorCode.RESOURCE_NOT_FOUND])(
      'FR-ORG-002 closes the edit and reads the list again after %s',
      (code) => {
        update.mockReturnValue(throwError(() => error(code, 'Mensaje del backend.')));

        presenter.update(freezer, 'Congelador A', '300');

        expect(view.showUpdateOutdated).toHaveBeenCalledWith('Mensaje del backend.');
        expect(list).toHaveBeenCalledTimes(2);
      },
    );

    it('FR-ORG-002 shows the generic message when the failure is not an answer of the API', () => {
      update.mockReturnValue(throwError(() => 'boom'));

      presenter.update(freezer, 'Congelador A', '300');

      expect(view.showUpdateError).toHaveBeenCalledWith(ApiError.unknown().message);
    });
  });
});
