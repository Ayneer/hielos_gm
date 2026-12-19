import { Site } from '../model/site.model';
import { SiteEditArgs } from './site-edit.args';

/** Inputs of SiteListComponent (FR-ORG-003). */
export interface SiteListArgs {
  /** The sites in the order of the backend; null until the first list arrives. */
  readonly sites: readonly Site[] | null;
  readonly loading: boolean;
  /** The site being renamed, or null. */
  readonly editing: SiteEditArgs | null;
  /** The page allows opening an edit: not while a new name is on its way. */
  readonly canEdit: boolean;
}
