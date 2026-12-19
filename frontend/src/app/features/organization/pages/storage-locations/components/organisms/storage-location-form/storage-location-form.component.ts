// FR-ORG-002: organism with the form of a new storage location of the active site: its name, its
// unit (kg, the only one of the business, chosen when creating and never edited) and its capacity in
// Colombian format, the message of a failure, and Cancel and Create at the end, because it goes
// inside the modal of the page. The page keeps the state and decides whether to create.

import { Component, computed, input, output } from '@angular/core';
import { AlertComponent } from '../../../../../../../shared/components/atoms/alert/alert.component';
import { ButtonComponent } from '../../../../../../../shared/components/atoms/button/button.component';
import { FormFieldComponent } from '../../../../../../../shared/components/molecules/form-field/form-field.component';
import { AlertArgs } from '../../../../../../../shared/arguments/alert.args';
import { ButtonArgs } from '../../../../../../../shared/arguments/button.args';
import { FormFieldArgs } from '../../../../../../../shared/arguments/form-field.args';
import { StorageLocationFormArgs } from '../../../arguments/storage-location-form.args';
import { InventoryUnit } from '../../../model/inventory-unit.model';

@Component({
  imports: [AlertComponent, ButtonComponent, FormFieldComponent],
  selector: 'app-storage-location-form',
  templateUrl: './storage-location-form.component.html',
})
export class StorageLocationFormComponent {
  readonly args = input.required<StorageLocationFormArgs>();
  readonly nameChange = output<string>();
  readonly capacityChange = output<string>();
  readonly create = output<void>();
  readonly cancelCreate = output<void>();

  /** The units that may be chosen, with their name in Spanish. */
  protected readonly units = [{ value: InventoryUnit.KG, label: 'kg' }];
  protected readonly errorArgs: AlertArgs = { tone: 'danger' };
  protected readonly nameArgs = computed<FormFieldArgs>(() => ({
    id: 'new-storage-location-name',
    label: 'Nombre del almacenamiento',
    type: 'text',
    value: this.args().name,
    autocomplete: 'off',
    error: this.args().nameError,
  }));
  protected readonly capacityArgs = computed<FormFieldArgs>(() => ({
    id: 'new-storage-location-capacity',
    label: 'Capacidad (kg)',
    type: 'text',
    value: this.args().capacity,
    autocomplete: 'off',
    inputMode: 'decimal',
    hint: 'Usa coma para los decimales, por ejemplo 1.500,5.',
    error: this.args().capacityError,
  }));
  protected readonly cancelArgs: ButtonArgs = {
    label: 'Cancelar',
    type: 'button',
    look: 'outline-secondary',
  };
  protected readonly createArgs = computed<ButtonArgs>(() => ({
    label: 'Crear',
    type: 'submit',
    disabled: !this.args().canCreate,
    busy: this.args().creating,
    busyLabel: 'Creando…',
  }));

  protected changeName(name: string): void {
    this.nameChange.emit(name);
  }

  protected changeCapacity(capacity: string): void {
    this.capacityChange.emit(capacity);
  }

  protected cancelForm(): void {
    this.cancelCreate.emit();
  }

  /** The page decides whether to create; the browser never sends the form by itself. */
  protected submitForm(event: Event): void {
    event.preventDefault();
    this.create.emit();
  }
}
