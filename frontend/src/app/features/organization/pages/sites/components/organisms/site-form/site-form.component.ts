// FR-ORG-003: organism with the form of a new site: its name, the message of a failure and
// Create. The page keeps the state and decides whether to create.

import { Component, computed, input, output } from '@angular/core';
import { AlertComponent } from '../../../../../../../shared/components/atoms/alert/alert.component';
import { ButtonComponent } from '../../../../../../../shared/components/atoms/button/button.component';
import { FormFieldComponent } from '../../../../../../../shared/components/molecules/form-field/form-field.component';
import { AlertArgs } from '../../../../../../../shared/arguments/alert.args';
import { ButtonArgs } from '../../../../../../../shared/arguments/button.args';
import { FormFieldArgs } from '../../../../../../../shared/arguments/form-field.args';
import { SiteFormArgs } from '../../../arguments/site-form.args';

@Component({
  imports: [AlertComponent, ButtonComponent, FormFieldComponent],
  selector: 'app-site-form',
  templateUrl: './site-form.component.html',
})
export class SiteFormComponent {
  readonly args = input.required<SiteFormArgs>();
  readonly nameChange = output<string>();
  readonly create = output<void>();

  protected readonly errorArgs: AlertArgs = { tone: 'danger' };
  protected readonly nameArgs = computed<FormFieldArgs>(() => ({
    id: 'new-site-name',
    label: 'Nombre de la nueva sede',
    type: 'text',
    value: this.args().name,
    autocomplete: 'off',
    error: this.args().nameError,
  }));
  protected readonly createArgs = computed<ButtonArgs>(() => ({
    label: 'Crear sede',
    type: 'submit',
    disabled: !this.args().canCreate,
    busy: this.args().creating,
    busyLabel: 'Creando…',
  }));

  protected changeName(name: string): void {
    this.nameChange.emit(name);
  }

  /** The page decides whether to create; the browser never sends the form by itself. */
  protected submitForm(event: Event): void {
    event.preventDefault();
    this.create.emit();
  }
}
