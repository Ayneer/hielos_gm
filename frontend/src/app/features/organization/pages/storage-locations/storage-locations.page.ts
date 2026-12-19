// FR-ORG-002: the page of the storage locations of the active site, today only for the
// Administrator (FR-ORG-001 completes it). It shows the site in which the user works, lists its
// storage locations, creates one in a modal that opens with New storage location and ends with
// Cancel and Create (adjustment of the owner, 2026-12-19). It shows them as cards with a bar of
// what is stored against the capacity and a menu of three dots, whose Edit opens a modal with the
// name and the capacity, Cancel and Save. Cancel, the X and Escape close a modal and forget what
// was typed; the edit waits while its change is on its way. When the user changes the site in the selector of the main layout, the presenter tells the
// new site: the page clears the list and closes the modal and the edit, whose data belonged to the site before,
// and shows the storage locations of the new site (ADR-011). Without sites it asks to create one.
// The page checks the name (without spaces at the ends, from 1 to 100 characters) and the capacity
// (Colombian format, greater than 0, up to 3 decimals) while the user types, and keeps the state of
// the screen. Create and Save wait for the connection (NFR-UX-003); Save also waits for a change.

import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ConnectionStatusService } from '../../../../core/connection/connection-status.service';
import { AlertArgs } from '../../../../shared/arguments/alert.args';
import { ButtonArgs } from '../../../../shared/arguments/button.args';
import { AlertComponent } from '../../../../shared/components/atoms/alert/alert.component';
import { ModalArgs } from '../../../../shared/arguments/modal.args';
import { ButtonComponent } from '../../../../shared/components/atoms/button/button.component';
import { ModalComponent } from '../../../../shared/components/molecules/modal/modal.component';
import { VisibleSite } from '../../../../shared/model/visible-site.model';
import { StorageLocationEditArgs } from './arguments/storage-location-edit.args';
import { StorageLocationFormArgs } from './arguments/storage-location-form.args';
import { StorageLocationListArgs } from './arguments/storage-location-list.args';
import { StorageLocationEditFormComponent } from './components/organisms/storage-location-edit-form/storage-location-edit-form.component';
import { StorageLocationFormComponent } from './components/organisms/storage-location-form/storage-location-form.component';
import { StorageLocationListComponent } from './components/organisms/storage-location-list/storage-location-list.component';
import { StorageLocationsView } from './interfaces/storage-locations.view';
import { StorageCapacity } from './model/storage-capacity.model';
import { StorageLocationName } from './model/storage-location-name.model';
import { StorageLocation } from './model/storage-location.model';
import { StorageLocationsPresenter } from './presenters/storage-locations/storage-locations.presenter';

@Component({
  imports: [
    RouterLink,
    AlertComponent,
    ButtonComponent,
    ModalComponent,
    StorageLocationEditFormComponent,
    StorageLocationFormComponent,
    StorageLocationListComponent,
  ],
  selector: 'app-storage-locations-page',
  templateUrl: './storage-locations.page.html',
})
export class StorageLocationsPage implements OnInit, StorageLocationsView {
  /** The same text that the backend gives for STORAGE_LOCATION_NAME_INVALID. */
  private static readonly NAME_TOO_LONG =
    'Escribe el nombre del almacenamiento, de hasta 100 caracteres.';

  /** The same text that the backend gives for STORAGE_CAPACITY_INVALID. */
  private static readonly CAPACITY_INVALID =
    'Escribe una capacidad mayor que 0, con hasta 3 decimales.';

  private readonly online = inject(ConnectionStatusService).online;
  private readonly presenter = new StorageLocationsPresenter(this);

  protected readonly errorArgs: AlertArgs = { tone: 'danger' };
  protected readonly noSiteArgs: AlertArgs = { tone: 'info' };
  protected readonly retryArgs: ButtonArgs = {
    label: 'Intentar de nuevo',
    type: 'button',
    look: 'outline-secondary',
  };
  protected readonly newArgs: ButtonArgs = {
    label: 'Nuevo almacenamiento',
    type: 'button',
    icon: 'plus-lg',
  };
  /** The active site; undefined until the presenter tells it, null when the user sees no site. */
  protected readonly activeSite = signal<VisibleSite | null | undefined>(undefined);
  protected readonly locations = signal<readonly StorageLocation[] | null>(null);
  protected readonly loading = signal(false);
  protected readonly loadError = signal<string | null>(null);
  protected readonly notice = signal<{ args: AlertArgs; message: string } | null>(null);

  /** The modal of the new storage location is open. */
  protected readonly createOpen = signal(false);
  private readonly newName = signal('');
  private readonly newCapacity = signal('');
  private readonly newNameRejection = signal<string | null>(null);
  private readonly newCapacityRejection = signal<string | null>(null);
  private readonly createError = signal<string | null>(null);
  private readonly creating = signal(false);

  /** The storage location being edited, or null, and its data as the user is typing them. */
  private readonly editingLocation = signal<StorageLocation | null>(null);
  private readonly editName = signal('');
  private readonly editCapacity = signal('');
  private readonly editNameRejection = signal<string | null>(null);
  private readonly editCapacityRejection = signal<string | null>(null);
  private readonly editError = signal<string | null>(null);
  private readonly updating = signal(false);

  protected readonly modalArgs = computed<ModalArgs>(() => ({
    id: 'new-storage-location-modal',
    title: 'Nuevo almacenamiento',
    open: this.createOpen(),
  }));

  protected readonly formArgs = computed<StorageLocationFormArgs>(() => ({
    name: this.newName(),
    nameError: StorageLocationsPage.nameError(this.newName()) ?? this.newNameRejection(),
    capacity: this.newCapacity(),
    capacityError:
      StorageLocationsPage.capacityError(this.newCapacity()) ?? this.newCapacityRejection(),
    errorMessage: this.createError(),
    canCreate:
      this.online() &&
      StorageLocationName.isValid(this.newName()) &&
      StorageCapacity.isValid(this.newCapacity()) &&
      !this.creating(),
    creating: this.creating(),
  }));

  /** The edit when it may be saved now, or null: valid, changed, online and not saving. */
  private readonly editToSave = computed(() => {
    const location = this.editingLocation();
    const name = this.editName();
    const capacity = this.editCapacity();
    const changed =
      location !== null &&
      (StorageLocationName.normalize(name) !== location.name ||
        !StorageCapacity.sameAs(capacity, location.capacity));
    return location !== null &&
      changed &&
      this.online() &&
      StorageLocationName.isValid(name) &&
      StorageCapacity.isValid(capacity) &&
      !this.updating()
      ? { location, name, capacity }
      : null;
  });

  protected readonly listArgs = computed<StorageLocationListArgs>(() => ({
    locations: this.locations(),
    stored: {},
    loading: this.loading(),
    canEdit: !this.updating(),
  }));

  protected readonly editModalArgs = computed<ModalArgs>(() => ({
    id: 'edit-storage-location-modal',
    title: 'Editar almacenamiento',
    open: this.editingLocation() !== null,
  }));

  /** The storage location being edited and its data as the user is typing them, or null. */
  protected readonly editArgs = computed<StorageLocationEditArgs | null>(() => {
    const location = this.editingLocation();
    return location === null
      ? null
      : {
          storageLocationId: location.id,
          name: this.editName(),
          nameError: StorageLocationsPage.nameError(this.editName()) ?? this.editNameRejection(),
          capacity: this.editCapacity(),
          capacityError:
            StorageLocationsPage.capacityError(this.editCapacity()) ?? this.editCapacityRejection(),
          errorMessage: this.editError(),
          canSave: this.editToSave() !== null,
          saving: this.updating(),
        };
  });

  ngOnInit(): void {
    this.presenter.start();
  }

  protected retryLoad(): void {
    this.loadError.set(null);
    this.presenter.load();
  }

  protected openCreate(): void {
    this.notice.set(null);
    this.clearNewStorageLocation();
    this.createOpen.set(true);
  }

  /** Cancel, the X or Escape: the modal closes and forgets what was typed. */
  protected closeCreate(): void {
    this.createOpen.set(false);
    this.clearNewStorageLocation();
  }

  protected changeNewName(text: string): void {
    this.newName.set(text);
    this.newNameRejection.set(null);
    this.createError.set(null);
  }

  protected changeNewCapacity(text: string): void {
    this.newCapacity.set(text);
    this.newCapacityRejection.set(null);
    this.createError.set(null);
  }

  protected createStorageLocation(): void {
    if (this.formArgs().canCreate) {
      this.notice.set(null);
      this.presenter.create(this.newName(), this.newCapacity());
    }
  }

  protected startEdit(location: StorageLocation): void {
    this.notice.set(null);
    this.editNameRejection.set(null);
    this.editCapacityRejection.set(null);
    this.editError.set(null);
    this.editingLocation.set(location);
    this.editName.set(location.name);
    this.editCapacity.set(StorageCapacity.format(location.capacity));
  }

  protected changeEditName(text: string): void {
    this.editName.set(text);
    this.editNameRejection.set(null);
    this.editError.set(null);
  }

  protected changeEditCapacity(text: string): void {
    this.editCapacity.set(text);
    this.editCapacityRejection.set(null);
    this.editError.set(null);
  }

  protected saveEdit(): void {
    const editing = this.editToSave();
    if (editing !== null) {
      this.notice.set(null);
      this.presenter.update(editing.location, editing.name, editing.capacity);
    }
  }

  /** Cancel, the X or Escape; not while the change is on its way, whose answer closes it. */
  protected cancelEdit(): void {
    if (!this.updating()) {
      this.editingLocation.set(null);
    }
  }

  showActiveSite(site: VisibleSite | null): void {
    this.activeSite.set(site);
    this.locations.set(null);
    this.loadError.set(null);
    this.notice.set(null);
    this.closeCreate();
    this.editingLocation.set(null);
  }

  showLoading(loading: boolean): void {
    this.loading.set(loading);
  }

  showStorageLocations(locations: readonly StorageLocation[]): void {
    this.loadError.set(null);
    this.locations.set(locations);
  }

  showLoadError(message: string): void {
    this.loadError.set(message);
  }

  showCreating(creating: boolean): void {
    this.creating.set(creating);
  }

  showCreated(location: StorageLocation): void {
    this.closeCreate();
    const site = this.activeSite();
    const message = site
      ? `Se creó el almacenamiento ${location.name} en ${site.name}.`
      : `Se creó el almacenamiento ${location.name}.`;
    this.notice.set({ args: { tone: 'success' }, message });
  }

  showCreateNameRejected(message: string): void {
    this.newNameRejection.set(message);
  }

  showCreateCapacityRejected(message: string): void {
    this.newCapacityRejection.set(message);
  }

  showCreateError(message: string): void {
    this.createError.set(message);
  }

  showUpdating(updating: boolean): void {
    this.updating.set(updating);
  }

  showUpdated(location: StorageLocation): void {
    this.editingLocation.set(null);
    this.notice.set({
      args: { tone: 'success' },
      message: `Se guardó el almacenamiento ${location.name}.`,
    });
  }

  showUpdateNameRejected(message: string): void {
    this.editNameRejection.set(message);
  }

  showUpdateCapacityRejected(message: string): void {
    this.editCapacityRejection.set(message);
  }

  showUpdateOutdated(message: string): void {
    this.editingLocation.set(null);
    this.notice.set({ args: { tone: 'warning' }, message });
  }

  showUpdateError(message: string): void {
    this.editError.set(message);
  }

  private clearNewStorageLocation(): void {
    this.newName.set('');
    this.newCapacity.set('');
    this.newNameRejection.set(null);
    this.newCapacityRejection.set(null);
    this.createError.set(null);
  }

  /** The message of a name too long while typing; an empty name only disables the button. */
  private static nameError(text: string): string | null {
    return StorageLocationName.isTooLong(text) ? StorageLocationsPage.NAME_TOO_LONG : null;
  }

  /** The message of a typed capacity that is not valid; an empty one only disables the button. */
  private static capacityError(text: string): string | null {
    return text.trim() !== '' && !StorageCapacity.isValid(text)
      ? StorageLocationsPage.CAPACITY_INVALID
      : null;
  }
}
