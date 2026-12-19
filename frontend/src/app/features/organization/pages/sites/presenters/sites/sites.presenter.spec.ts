import { TestBed } from '@angular/core/testing';
import { EMPTY, of, Subject, throwError } from 'rxjs';
import { ApiError } from '../../../../../../shared/model/api-error.model';
import { ApiErrorCode } from '../../../../../../shared/model/api-error-code.model';
import { SitesView } from '../../interfaces/sites.view';
import { Site } from '../../model/site.model';
import { SiteStatus } from '../../model/site-status.model';
import { CreateSiteUseCase } from '../../use-cases/create-site/create-site.use-case';
import { ListSitesUseCase } from '../../use-cases/list-sites/list-sites.use-case';
import { RefreshVisibleSitesUseCase } from '../../use-cases/refresh-visible-sites/refresh-visible-sites.use-case';
import { RenameSiteUseCase } from '../../use-cases/rename-site/rename-site.use-case';
import { SitesPresenter } from './sites.presenter';

// FR-ORG-003: the presenter lists, creates and renames sites with what the page already
// validated, decides by the code of the error (ADR-005) and tells the page what to show. After
// each change it reads the list again, in the order of the backend.

const main = new Site('s-1', 'Sede principal', SiteStatus.ACTIVE, 0);
const north = new Site('s-2', 'Sede norte', SiteStatus.ACTIVE, 1);
const taken = 'Ya existe una sede con ese nombre. Escribe otro.';
const changed = 'Otra persona cambió estos datos. Vuelve a cargarlos e intenta de nuevo.';
const denied = 'No tienes permiso para esta acción.';

function viewDouble(): jest.Mocked<SitesView> {
  return {
    showLoading: jest.fn(),
    showSites: jest.fn(),
    showLoadError: jest.fn(),
    showCreating: jest.fn(),
    showCreated: jest.fn(),
    showCreateNameRejected: jest.fn(),
    showCreateError: jest.fn(),
    showRenaming: jest.fn(),
    showRenamed: jest.fn(),
    showRenameNameRejected: jest.fn(),
    showRenameOutdated: jest.fn(),
    showRenameError: jest.fn(),
  };
}

describe('FR-ORG-003 SitesPresenter', () => {
  let list: jest.Mock;
  let create: jest.Mock;
  let rename: jest.Mock;
  let refresh: jest.Mock;
  let view: jest.Mocked<SitesView>;
  let presenter: SitesPresenter;

  beforeEach(() => {
    list = jest.fn().mockReturnValue(of([main, north]));
    create = jest.fn().mockReturnValue(of(north));
    rename = jest.fn().mockReturnValue(of(main));
    refresh = jest.fn().mockReturnValue(of(undefined));
    TestBed.configureTestingModule({
      providers: [
        { provide: RefreshVisibleSitesUseCase, useValue: { execute: refresh } },
        { provide: ListSitesUseCase, useValue: { execute: list } },
        { provide: CreateSiteUseCase, useValue: { execute: create } },
        { provide: RenameSiteUseCase, useValue: { execute: rename } },
      ],
    });
    view = viewDouble();
    presenter = TestBed.runInInjectionContext(() => new SitesPresenter(view));
  });

  describe('listing', () => {
    it('FR-ORG-003 tells the page that it is loading and then the sites', () => {
      const answer = new Subject<readonly Site[]>();
      list.mockReturnValue(answer);

      presenter.load();

      expect(view.showLoading).toHaveBeenLastCalledWith(true);
      answer.next([main, north]);
      expect(view.showLoading).toHaveBeenLastCalledWith(false);
      expect(view.showSites).toHaveBeenCalledWith([main, north]);
    });

    it.each([
      ['access denied', ApiError.fromProblem(ApiErrorCode.ACCESS_DENIED, denied), denied],
      ['a network error', ApiError.network(), ApiError.network().message],
      ['an error that is not of the API', new Error('boom'), ApiError.unknown().message],
    ])('FR-ORG-003 tells the page the message of %s', (...[, error, message]) => {
      list.mockReturnValue(throwError(() => error));

      presenter.load();

      expect(view.showLoading).toHaveBeenLastCalledWith(false);
      expect(view.showLoadError).toHaveBeenCalledWith(message);
      expect(view.showSites).not.toHaveBeenCalled();
    });
  });

  // FR-ORG-002: the selector of the active site lists the sites of the session, so after creating
  // or renaming a site the session is read again and the selector shows it without a reload.
  describe('FR-ORG-002 the sites of the selector', () => {
    it('FR-ORG-002 reads the sites of the session again after creating a site', () => {
      presenter.create('Sede norte');

      expect(refresh).toHaveBeenCalledTimes(1);
    });

    it('FR-ORG-002 reads the sites of the session again after renaming a site', () => {
      presenter.rename(main, 'Sede centro');

      expect(refresh).toHaveBeenCalledTimes(1);
    });

    it('FR-ORG-002 does not read them when nothing changed', () => {
      create.mockReturnValue(throwError(() => ApiError.network()));
      rename.mockReturnValue(throwError(() => ApiError.network()));

      presenter.create('Sede norte');
      presenter.rename(main, 'Sede centro');

      expect(refresh).not.toHaveBeenCalled();
    });

    it('FR-ORG-002 keeps the saved site on screen when the session could not be read again', () => {
      refresh.mockReturnValue(throwError(() => ApiError.network()));

      presenter.create('Sede norte');

      expect(view.showCreated).toHaveBeenCalledWith(north);
      expect(view.showCreateError).not.toHaveBeenCalled();
    });
  });

  describe('creating', () => {
    it('FR-ORG-003 creates the site, tells the page and reads the list again', () => {
      const answer = new Subject<Site>();
      create.mockReturnValue(answer);

      presenter.create('Sede norte');

      expect(create).toHaveBeenCalledWith('Sede norte');
      expect(view.showCreating).toHaveBeenLastCalledWith(true);
      expect(list).not.toHaveBeenCalled();
      answer.next(north);
      expect(view.showCreating).toHaveBeenLastCalledWith(false);
      expect(view.showCreated).toHaveBeenCalledWith(north);
      expect(list).toHaveBeenCalledTimes(1);
      expect(view.showSites).toHaveBeenCalledWith([main, north]);
    });

    it.each([
      [ApiErrorCode.SITE_NAME_TAKEN, taken],
      [ApiErrorCode.SITE_NAME_INVALID, 'Escribe el nombre de la sede, de hasta 100 caracteres.'],
    ])('FR-ORG-003 shows %s under the name and keeps it', (...[code, message]) => {
      create.mockReturnValue(throwError(() => ApiError.fromProblem(code, message)));

      presenter.create('Sede principal');

      expect(view.showCreating).toHaveBeenLastCalledWith(false);
      expect(view.showCreateNameRejected).toHaveBeenCalledWith(message);
      expect(view.showCreateError).not.toHaveBeenCalled();
      expect(view.showCreated).not.toHaveBeenCalled();
      expect(list).not.toHaveBeenCalled();
    });

    it.each([
      ['access denied', ApiError.fromProblem(ApiErrorCode.ACCESS_DENIED, denied), denied],
      ['a network error', ApiError.network(), ApiError.network().message],
      ['an error that is not of the API', new Error('boom'), ApiError.unknown().message],
    ])('FR-ORG-003 shows the message of %s for the whole form', (...[, error, message]) => {
      create.mockReturnValue(throwError(() => error));

      presenter.create('Sede norte');

      expect(view.showCreateError).toHaveBeenCalledWith(message);
      expect(view.showCreateNameRejected).not.toHaveBeenCalled();
    });

    it('NFR-DATA-003 does nothing more when the use case sends nothing during another creation', () => {
      create.mockReturnValue(EMPTY);

      presenter.create('Sede norte');

      expect(view.showCreated).not.toHaveBeenCalled();
      expect(view.showCreateError).not.toHaveBeenCalled();
    });
  });

  describe('renaming', () => {
    const renamed = new Site('s-1', 'Sede centro', SiteStatus.ACTIVE, 1);

    it('FR-ORG-003 renames the site, tells the page and reads the list again', () => {
      const answer = new Subject<Site>();
      rename.mockReturnValue(answer);

      presenter.rename(main, 'Sede centro');

      expect(rename).toHaveBeenCalledWith(main, 'Sede centro');
      expect(view.showRenaming).toHaveBeenLastCalledWith(true);
      answer.next(renamed);
      expect(view.showRenaming).toHaveBeenLastCalledWith(false);
      expect(view.showRenamed).toHaveBeenCalledWith(renamed);
      expect(list).toHaveBeenCalledTimes(1);
    });

    it.each([ApiErrorCode.SITE_NAME_TAKEN, ApiErrorCode.SITE_NAME_INVALID])(
      'FR-ORG-003 shows %s under the new name and keeps it',
      (code) => {
        rename.mockReturnValue(throwError(() => ApiError.fromProblem(code, taken)));

        presenter.rename(main, 'Sede norte');

        expect(view.showRenaming).toHaveBeenLastCalledWith(false);
        expect(view.showRenameNameRejected).toHaveBeenCalledWith(taken);
        expect(list).not.toHaveBeenCalled();
      },
    );

    it.each([
      [ApiErrorCode.CONCURRENT_MODIFICATION, changed],
      [ApiErrorCode.RESOURCE_NOT_FOUND, 'No encontramos lo que buscas.'],
    ])(
      'FR-ORG-003 tells the page that the site changed (%s) and reads the list again',
      (...[code, message]) => {
        rename.mockReturnValue(throwError(() => ApiError.fromProblem(code, message)));

        presenter.rename(main, 'Sede centro');

        expect(view.showRenameOutdated).toHaveBeenCalledWith(message);
        expect(view.showRenameError).not.toHaveBeenCalled();
        expect(list).toHaveBeenCalledTimes(1);
        expect(view.showSites).toHaveBeenCalledWith([main, north]);
      },
    );

    it.each([
      ['access denied', ApiError.fromProblem(ApiErrorCode.ACCESS_DENIED, denied), denied],
      ['a network error', ApiError.network(), ApiError.network().message],
      ['an error that is not of the API', new Error('boom'), ApiError.unknown().message],
    ])('FR-ORG-003 shows the message of %s and keeps the edit open', (...[, error, message]) => {
      rename.mockReturnValue(throwError(() => error));

      presenter.rename(main, 'Sede centro');

      expect(view.showRenameError).toHaveBeenCalledWith(message);
      expect(view.showRenameOutdated).not.toHaveBeenCalled();
      expect(list).not.toHaveBeenCalled();
    });
  });
});
