// FR-ORG-003: lists, creates and renames sites with what the page already validated and tells
// the page what to show. It decides by the code of the error (ADR-005): a name taken or not valid
// goes under the field; a site that someone else changed, or that no longer exists, closes the
// edit and reads the list again; anything else, such as 403 ACCESS_DENIED or no connection, is a
// message for the whole form. After each change it reads the list again, in the order of the
// backend. FR-ORG-002: after creating or renaming a site it also reads the session again, so the
// selector of the active site shows the change; if that fails, the next reload shows it.

import { inject } from '@angular/core';
import { ApiError } from '../../../../../../shared/model/api-error.model';
import { ApiErrorCode } from '../../../../../../shared/model/api-error-code.model';
import { Site } from '../../model/site.model';
import { CreateSiteUseCase } from '../../use-cases/create-site/create-site.use-case';
import { ListSitesUseCase } from '../../use-cases/list-sites/list-sites.use-case';
import { RefreshVisibleSitesUseCase } from '../../use-cases/refresh-visible-sites/refresh-visible-sites.use-case';
import { RenameSiteUseCase } from '../../use-cases/rename-site/rename-site.use-case';
import { SitesView } from '../../interfaces/sites.view';

export class SitesPresenter {
  /** The backend refused the name itself: the page shows it under the field. */
  private static readonly NAME_CODES: readonly ApiErrorCode[] = [
    ApiErrorCode.SITE_NAME_TAKEN,
    ApiErrorCode.SITE_NAME_INVALID,
  ];

  /** The site that was read is no longer the current one. */
  private static readonly OUTDATED_CODES: readonly ApiErrorCode[] = [
    ApiErrorCode.CONCURRENT_MODIFICATION,
    ApiErrorCode.RESOURCE_NOT_FOUND,
  ];

  private readonly listSitesUseCase = inject(ListSitesUseCase);
  private readonly createSiteUseCase = inject(CreateSiteUseCase);
  private readonly renameSiteUseCase = inject(RenameSiteUseCase);
  private readonly refreshVisibleSitesUseCase = inject(RefreshVisibleSitesUseCase);

  /** Created by its page, which passes itself as the view: `new Presenter(this)`. */
  constructor(private readonly view: SitesView) {}

  load(): void {
    this.view.showLoading(true);
    this.listSitesUseCase.execute().subscribe({
      next: (sites) => {
        this.view.showLoading(false);
        this.view.showSites(sites);
      },
      error: (error: unknown) => {
        this.view.showLoading(false);
        this.view.showLoadError(SitesPresenter.apiError(error).message);
      },
    });
  }

  create(name: string): void {
    this.view.showCreating(true);
    this.createSiteUseCase.execute(name).subscribe({
      next: (site) => {
        this.view.showCreating(false);
        this.view.showCreated(site);
        this.load();
        this.refreshVisibleSites();
      },
      error: (error: unknown) => {
        this.view.showCreating(false);
        const apiError = SitesPresenter.apiError(error);
        if (SitesPresenter.NAME_CODES.includes(apiError.code)) {
          this.view.showCreateNameRejected(apiError.message);
          return;
        }
        this.view.showCreateError(apiError.message);
      },
    });
  }

  rename(site: Site, name: string): void {
    this.view.showRenaming(true);
    this.renameSiteUseCase.execute(site, name).subscribe({
      next: (renamed) => {
        this.view.showRenaming(false);
        this.view.showRenamed(renamed);
        this.load();
        this.refreshVisibleSites();
      },
      error: (error: unknown) => {
        this.view.showRenaming(false);
        const apiError = SitesPresenter.apiError(error);
        if (SitesPresenter.NAME_CODES.includes(apiError.code)) {
          this.view.showRenameNameRejected(apiError.message);
          return;
        }
        if (SitesPresenter.OUTDATED_CODES.includes(apiError.code)) {
          this.view.showRenameOutdated(apiError.message);
          this.load();
          return;
        }
        this.view.showRenameError(apiError.message);
      },
    });
  }

  /** The selector of the active site follows the change; a failure leaves it for the next reload. */
  private refreshVisibleSites(): void {
    this.refreshVisibleSitesUseCase.execute().subscribe({ error: () => undefined });
  }

  private static apiError(error: unknown): ApiError {
    return error instanceof ApiError ? error : ApiError.unknown();
  }
}
