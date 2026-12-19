// FR-ORG-003: the page of the sites, only for the Administrator of the organization. It lists
// the sites with their state, creates one with the form and renames one in its row. The page
// checks the name while the user types (without spaces at the ends, from 1 to 100 characters) and
// keeps the state of the screen; its presenter calls the use cases and tells the page what to show
// through SitesView. Create and Save wait for the connection (NFR-UX-003), and Save also waits for
// a name different from the current one. A notice at the top says what was saved, or why an edit
// was closed.

import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { ConnectionStatusService } from '../../../../core/connection/connection-status.service';
import { AlertArgs } from '../../../../shared/arguments/alert.args';
import { ButtonArgs } from '../../../../shared/arguments/button.args';
import { AlertComponent } from '../../../../shared/components/atoms/alert/alert.component';
import { ButtonComponent } from '../../../../shared/components/atoms/button/button.component';
import { SiteFormArgs } from './arguments/site-form.args';
import { SiteListArgs } from './arguments/site-list.args';
import { SiteFormComponent } from './components/organisms/site-form/site-form.component';
import { SiteListComponent } from './components/organisms/site-list/site-list.component';
import { SitesView } from './interfaces/sites.view';
import { SiteName } from './model/site-name.model';
import { Site } from './model/site.model';
import { SitesPresenter } from './presenters/sites/sites.presenter';

@Component({
  imports: [AlertComponent, ButtonComponent, SiteFormComponent, SiteListComponent],
  selector: 'app-sites-page',
  templateUrl: './sites.page.html',
})
export class SitesPage implements OnInit, SitesView {
  /** The same text that the backend gives for SITE_NAME_INVALID. */
  private static readonly TOO_LONG = 'Escribe el nombre de la sede, de hasta 100 caracteres.';

  private readonly online = inject(ConnectionStatusService).online;
  private readonly presenter = new SitesPresenter(this);

  protected readonly errorArgs: AlertArgs = { tone: 'danger' };
  protected readonly retryArgs: ButtonArgs = {
    label: 'Intentar de nuevo',
    type: 'button',
    look: 'outline-secondary',
  };
  protected readonly sites = signal<readonly Site[] | null>(null);
  protected readonly loading = signal(false);
  protected readonly loadError = signal<string | null>(null);
  protected readonly notice = signal<{ args: AlertArgs; message: string } | null>(null);

  protected readonly newName = signal('');
  private readonly newNameRejection = signal<string | null>(null);
  private readonly createError = signal<string | null>(null);
  private readonly creating = signal(false);

  /** The site being renamed, or null, and its name as the user is typing it. */
  private readonly editingSite = signal<Site | null>(null);
  private readonly editName = signal('');
  private readonly editNameRejection = signal<string | null>(null);
  private readonly editError = signal<string | null>(null);
  private readonly renaming = signal(false);

  protected readonly formArgs = computed<SiteFormArgs>(() => ({
    name: this.newName(),
    nameError: SiteName.isTooLong(this.newName()) ? SitesPage.TOO_LONG : this.newNameRejection(),
    errorMessage: this.createError(),
    canCreate: this.online() && SiteName.isValid(this.newName()) && !this.creating(),
    creating: this.creating(),
  }));

  /** The edit when its name may be saved now, or null: valid, changed, online and not saving. */
  private readonly editToSave = computed(() => {
    const site = this.editingSite();
    const name = this.editName();
    return site !== null &&
      this.online() &&
      SiteName.isValid(name) &&
      SiteName.normalize(name) !== site.name &&
      !this.renaming()
      ? { site, name }
      : null;
  });

  protected readonly listArgs = computed<SiteListArgs>(() => {
    const site = this.editingSite();
    const name = this.editName();
    return {
      sites: this.sites(),
      loading: this.loading(),
      canEdit: !this.renaming(),
      editing:
        site === null
          ? null
          : {
              siteId: site.id,
              name,
              nameError: SiteName.isTooLong(name) ? SitesPage.TOO_LONG : this.editNameRejection(),
              errorMessage: this.editError(),
              canSave: this.editToSave() !== null,
              saving: this.renaming(),
            },
    };
  });

  ngOnInit(): void {
    this.presenter.load();
  }

  protected retryLoad(): void {
    this.loadError.set(null);
    this.presenter.load();
  }

  protected changeNewName(text: string): void {
    this.newName.set(text);
    this.newNameRejection.set(null);
    this.createError.set(null);
  }

  protected createSite(): void {
    if (this.formArgs().canCreate) {
      this.notice.set(null);
      this.presenter.create(this.newName());
    }
  }

  protected startEdit(site: Site): void {
    this.notice.set(null);
    this.editNameRejection.set(null);
    this.editError.set(null);
    this.editingSite.set(site);
    this.editName.set(site.name);
  }

  protected changeEditName(text: string): void {
    this.editName.set(text);
    this.editNameRejection.set(null);
    this.editError.set(null);
  }

  protected saveEdit(): void {
    const editing = this.editToSave();
    if (editing !== null) {
      this.notice.set(null);
      this.presenter.rename(editing.site, editing.name);
    }
  }

  protected cancelEdit(): void {
    this.editingSite.set(null);
  }

  showLoading(loading: boolean): void {
    this.loading.set(loading);
  }

  showSites(sites: readonly Site[]): void {
    this.loadError.set(null);
    this.sites.set(sites);
  }

  showLoadError(message: string): void {
    this.loadError.set(message);
  }

  showCreating(creating: boolean): void {
    this.creating.set(creating);
  }

  showCreated(site: Site): void {
    this.newName.set('');
    this.notice.set({ args: { tone: 'success' }, message: `Se creó la sede ${site.name}.` });
  }

  showCreateNameRejected(message: string): void {
    this.newNameRejection.set(message);
  }

  showCreateError(message: string): void {
    this.createError.set(message);
  }

  showRenaming(renaming: boolean): void {
    this.renaming.set(renaming);
  }

  showRenamed(site: Site): void {
    this.editingSite.set(null);
    this.notice.set({ args: { tone: 'success' }, message: `Se guardó la sede ${site.name}.` });
  }

  showRenameNameRejected(message: string): void {
    this.editNameRejection.set(message);
  }

  showRenameOutdated(message: string): void {
    this.editingSite.set(null);
    this.notice.set({ args: { tone: 'warning' }, message });
  }

  showRenameError(message: string): void {
    this.editError.set(message);
  }
}
