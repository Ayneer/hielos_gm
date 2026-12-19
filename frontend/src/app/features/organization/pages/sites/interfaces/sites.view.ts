// FR-ORG-003: what SitesPresenter asks its page to show. The page implements it and passes itself
// to the presenter (ADR-001, section 2).

import { Site } from '../model/site.model';

export interface SitesView {
  /** The list is being read, or no longer. */
  showLoading(loading: boolean): void;
  /** The sites of the organization, in the order of the backend. */
  showSites(sites: readonly Site[]): void;
  /** The list could not be read; the page shows why and lets the user try again. */
  showLoadError(message: string): void;

  /** The new site is on its way, or no longer: the page disables or enables Create. */
  showCreating(creating: boolean): void;
  /** The backend created the site; the page clears the name and says so. */
  showCreated(site: Site): void;
  /** The backend refused the name (taken or not valid); the page shows why under it and keeps it. */
  showCreateNameRejected(message: string): void;
  /** The creation failed for another reason; the page keeps the name. */
  showCreateError(message: string): void;

  /** The new name is on its way, or no longer: the page disables or enables Save. */
  showRenaming(renaming: boolean): void;
  /** The backend saved the new name; the page closes the edit and says so. */
  showRenamed(site: Site): void;
  /** The backend refused the new name (taken or not valid); the page shows why under it. */
  showRenameNameRejected(message: string): void;
  /**
   * Someone else changed the site, or it no longer exists: the page closes the edit and shows
   * why; the presenter reads the list again.
   */
  showRenameOutdated(message: string): void;
  /** The change failed for another reason; the page keeps the edit open. */
  showRenameError(message: string): void;
}
