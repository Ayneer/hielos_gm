// FR-ORG-002: follows the active site of the tab and reads the storage locations of each site it
// changes to; a list still on its way for the site before is dropped, so a site never shows the
// data of another (ADR-011). It creates and edits with what the page already validated and tells
// the page what to show, deciding by the code of the error (ADR-005): a name or a capacity refused
// goes under its field; a storage location that someone else changed, or that is no longer in the
// active site, closes the edit and reads the list again; anything else, such as 403 ACCESS_DENIED
// or no connection, is a message for the whole form. When the backend no longer finds the active
// site (404 on the list or on creating), it reads the session again, so the selector keeps only
// the sites that the user sees now. Everything stops when the page closes.

import { DestroyRef, inject } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Subscription } from 'rxjs';
import { ApiError } from '../../../../../../shared/model/api-error.model';
import { ApiErrorCode } from '../../../../../../shared/model/api-error-code.model';
import { VisibleSite } from '../../../../../../shared/model/visible-site.model';
import { StorageLocationsView } from '../../interfaces/storage-locations.view';
import { StorageLocation } from '../../model/storage-location.model';
import { CreateStorageLocationUseCase } from '../../use-cases/create-storage-location/create-storage-location.use-case';
import { FollowActiveSiteUseCase } from '../../use-cases/follow-active-site/follow-active-site.use-case';
import { ListStorageLocationsUseCase } from '../../use-cases/list-storage-locations/list-storage-locations.use-case';
import { UpdateStorageLocationUseCase } from '../../use-cases/update-storage-location/update-storage-location.use-case';

export class StorageLocationsPresenter {
  /** The storage location that was read is no longer the current one in the active site. */
  private static readonly OUTDATED_CODES: readonly ApiErrorCode[] = [
    ApiErrorCode.CONCURRENT_MODIFICATION,
    ApiErrorCode.RESOURCE_NOT_FOUND,
  ];

  private readonly followActiveSiteUseCase = inject(FollowActiveSiteUseCase);
  private readonly listStorageLocationsUseCase = inject(ListStorageLocationsUseCase);
  private readonly createStorageLocationUseCase = inject(CreateStorageLocationUseCase);
  private readonly updateStorageLocationUseCase = inject(UpdateStorageLocationUseCase);
  private readonly destroyRef = inject(DestroyRef);
  private listing: Subscription | null = null;

  /** Created by its page, which passes itself as the view: `new Presenter(this)`. */
  constructor(private readonly view: StorageLocationsView) {
    this.destroyRef.onDestroy(() => this.stopListing());
  }

  /** Follows the active site until the page closes: shows it and reads its storage locations. */
  start(): void {
    this.followActiveSiteUseCase
      .execute()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((site) => this.showSite(site));
  }

  load(): void {
    this.stopListing();
    this.view.showLoading(true);
    this.listing = this.listStorageLocationsUseCase.execute().subscribe({
      next: (locations) => {
        this.view.showLoading(false);
        this.view.showStorageLocations(locations);
      },
      error: (error: unknown) => {
        this.view.showLoading(false);
        const apiError = StorageLocationsPresenter.apiError(error);
        this.view.showLoadError(apiError.message);
        this.refreshSitesWhenGone(apiError);
      },
    });
  }

  create(name: string, capacity: string): void {
    this.view.showCreating(true);
    this.createStorageLocationUseCase.execute(name, capacity).subscribe({
      next: (location) => {
        this.view.showCreating(false);
        this.view.showCreated(location);
        this.load();
      },
      error: (error: unknown) => {
        this.view.showCreating(false);
        const apiError = StorageLocationsPresenter.apiError(error);
        switch (apiError.code) {
          case ApiErrorCode.STORAGE_LOCATION_NAME_INVALID:
            this.view.showCreateNameRejected(apiError.message);
            return;
          case ApiErrorCode.STORAGE_CAPACITY_INVALID:
            this.view.showCreateCapacityRejected(apiError.message);
            return;
          default:
            this.view.showCreateError(apiError.message);
            this.refreshSitesWhenGone(apiError);
        }
      },
    });
  }

  update(location: StorageLocation, name: string, capacity: string): void {
    this.view.showUpdating(true);
    this.updateStorageLocationUseCase.execute(location, name, capacity).subscribe({
      next: (saved) => {
        this.view.showUpdating(false);
        this.view.showUpdated(saved);
        this.load();
      },
      error: (error: unknown) => {
        this.view.showUpdating(false);
        const apiError = StorageLocationsPresenter.apiError(error);
        if (apiError.code === ApiErrorCode.STORAGE_LOCATION_NAME_INVALID) {
          this.view.showUpdateNameRejected(apiError.message);
          return;
        }
        if (apiError.code === ApiErrorCode.STORAGE_CAPACITY_INVALID) {
          this.view.showUpdateCapacityRejected(apiError.message);
          return;
        }
        if (StorageLocationsPresenter.OUTDATED_CODES.includes(apiError.code)) {
          this.view.showUpdateOutdated(apiError.message);
          this.load();
          return;
        }
        this.view.showUpdateError(apiError.message);
      },
    });
  }

  private showSite(site: VisibleSite | null): void {
    this.view.showActiveSite(site);
    if (site === null) {
      this.stopListing();
      this.view.showLoading(false);
      return;
    }
    this.load();
  }

  /**
   * After a 404 on the list or on creating, the active site itself is gone: reads the sites again.
   * If that fails too, the message already on screen is enough.
   */
  private refreshSitesWhenGone(apiError: ApiError): void {
    if (apiError.code === ApiErrorCode.RESOURCE_NOT_FOUND) {
      this.followActiveSiteUseCase.refresh().subscribe({ error: () => undefined });
    }
  }

  private stopListing(): void {
    this.listing?.unsubscribe();
    this.listing = null;
  }

  private static apiError(error: unknown): ApiError {
    return error instanceof ApiError ? error : ApiError.unknown();
  }
}
