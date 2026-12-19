// FR-ORG-002: what StorageLocationsPresenter asks its page to show. The page implements it and
// passes itself to the presenter (ADR-001, section 2).

import { VisibleSite } from '../../../../../shared/model/visible-site.model';
import { StorageLocation } from '../model/storage-location.model';

export interface StorageLocationsView {
  /**
   * The active site, now or after a change; null when the user sees no site. The page clears the
   * list and closes the forms, because what they hold belongs to the site before.
   */
  showActiveSite(site: VisibleSite | null): void;

  /** The list is being read, or no longer. */
  showLoading(loading: boolean): void;
  /** The storage locations of the active site, in the order of the backend. */
  showStorageLocations(locations: readonly StorageLocation[]): void;
  /** The list could not be read; the page shows why and lets the user try again. */
  showLoadError(message: string): void;

  /** The new storage location is on its way, or no longer: the page disables or enables Create. */
  showCreating(creating: boolean): void;
  /** The backend created the storage location; the page closes the modal, clears it and says so. */
  showCreated(location: StorageLocation): void;
  /** The backend refused the name; the page shows why under it and keeps it. */
  showCreateNameRejected(message: string): void;
  /** The backend refused the capacity; the page shows why under it and keeps it. */
  showCreateCapacityRejected(message: string): void;
  /** The creation failed for another reason; the page keeps the form. */
  showCreateError(message: string): void;

  /** The change is on its way, or no longer: the page disables or enables Save. */
  showUpdating(updating: boolean): void;
  /** The backend saved the change; the page closes the edit and says so. */
  showUpdated(location: StorageLocation): void;
  /** The backend refused the new name; the page shows why under it. */
  showUpdateNameRejected(message: string): void;
  /** The backend refused the new capacity; the page shows why under it. */
  showUpdateCapacityRejected(message: string): void;
  /**
   * Someone else changed the storage location, or it is no longer in the active site: the page
   * closes the edit and shows why; the presenter reads the list again.
   */
  showUpdateOutdated(message: string): void;
  /** The change failed for another reason; the page keeps the edit open. */
  showUpdateError(message: string): void;
}
