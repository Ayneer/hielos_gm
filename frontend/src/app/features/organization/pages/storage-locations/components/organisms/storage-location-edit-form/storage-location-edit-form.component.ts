// FR-ORG-002: organism with the form to edit the name and the capacity of a storage location; its
// unit is not edited. It goes inside the modal of the page, so it ends with Cancel and Save. The
// page keeps the state and decides whether to save.

import { Component, computed, input, output } from '@angular/core';
import { AlertArgs } from '../../../../../../../shared/arguments/alert.args';
import { ButtonArgs } from '../../../../../../../shared/arguments/button.args';
import { FormFieldArgs } from '../../../../../../../shared/arguments/form-field.args';
import { AlertComponent } from '../../../../../../../shared/components/atoms/alert/alert.component';
import { ButtonComponent } from '../../../../../../../shared/components/atoms/button/button.component';
import { FormFieldComponent } from '../../../../../../../shared/components/molecules/form-field/form-field.component';
import { StorageLocationEditArgs } from '../../../arguments/storage-location-edit.args';

@Component({
  imports: [AlertComponent, ButtonComponent, FormFieldComponent],
  selector: 'app-storage-location-edit-form',
  templateUrl: './storage-location-edit-form.component.html',
})
export class StorageLocationEditFormComponent {
  readonly args = input.required<StorageLocationEditArgs>();
  readonly nameChange = output<string>();
  readonly capacityChange = output<string>();
  readonly save = output<void>();
  readonly cancelEdit = output<void>();

  protected readonly errorArgs: AlertArgs = { tone: 'danger' };
  protected readonly nameArgs = computed<FormFieldArgs>(() => ({
    id: `storage-location-name-${this.args().storageLocationId}`,
    label: 'Nombre del almacenamiento',
    type: 'text',
    value: this.args().name,
    autocomplete: 'off',
    error: this.args().nameError,
  }));
  protected readonly capacityArgs = computed<FormFieldArgs>(() => ({
    id: `storage-location-capacity-${this.args().storageLocationId}`,
    label: 'Capacidad (kg)',
    type: 'text',
    value: this.args().capacity,
    autocomplete: 'off',
    inputMode: 'decimal',
    error: this.args().capacityError,
  }));
  protected readonly cancelArgs = computed<ButtonArgs>(() => ({
    label: 'Cancelar',
    type: 'button',
    look: 'outline-secondary',
    disabled: this.args().saving,
  }));
  protected readonly saveArgs = computed<ButtonArgs>(() => ({
    label: 'Guardar',
    type: 'submit',
    disabled: !this.args().canSave,
    busy: this.args().saving,
    busyLabel: 'Guardando…',
  }));

  protected changeName(name: string): void {
    this.nameChange.emit(name);
  }

  protected changeCapacity(capacity: string): void {
    this.capacityChange.emit(capacity);
  }

  protected cancel(): void {
    this.cancelEdit.emit();
  }

  /** The page decides whether to save; the browser never sends the form by itself. */
  protected submitForm(event: Event): void {
    event.preventDefault();
    this.save.emit();
  }
}
