// FR-ORG-003: organism with the sites of the organization, each with its state in Spanish and
// Edit, which names the site for screen readers. The site being edited shows its name in a field,
// with Save and Cancel. The page keeps the state and decides what to do.

import { Component, computed, input, output } from '@angular/core';
import { AlertComponent } from '../../../../../../../shared/components/atoms/alert/alert.component';
import { ButtonComponent } from '../../../../../../../shared/components/atoms/button/button.component';
import { FormFieldComponent } from '../../../../../../../shared/components/molecules/form-field/form-field.component';
import { AlertArgs } from '../../../../../../../shared/arguments/alert.args';
import { ButtonArgs } from '../../../../../../../shared/arguments/button.args';
import { FormFieldArgs } from '../../../../../../../shared/arguments/form-field.args';
import { SiteEditArgs } from '../../../arguments/site-edit.args';
import { SiteListArgs } from '../../../arguments/site-list.args';
import { Site } from '../../../model/site.model';
import { SiteStatus } from '../../../model/site-status.model';

@Component({
  imports: [AlertComponent, ButtonComponent, FormFieldComponent],
  selector: 'app-site-list',
  templateUrl: './site-list.component.html',
  styleUrl: './site-list.component.scss',
})
export class SiteListComponent {
  /** The state of a site in Spanish (NFR-UX-001). */
  private static readonly STATUS_LABELS: Readonly<Record<SiteStatus, string>> = {
    [SiteStatus.ACTIVE]: 'Activa',
  };

  readonly args = input.required<SiteListArgs>();
  readonly edit = output<Site>();
  readonly editNameChange = output<string>();
  readonly save = output<void>();
  readonly editCancel = output<void>();

  protected readonly errorArgs: AlertArgs = { tone: 'danger' };
  /** The rows of the sites, or null until the first list arrives. */
  protected readonly rows = computed(() => {
    const editing = this.args().editing;
    return (
      this.args().sites?.map((site) => ({
        site,
        statusLabel: SiteListComponent.STATUS_LABELS[site.status],
        editArgs: {
          label: 'Editar',
          type: 'button',
          look: 'outline-secondary',
          disabled: !this.args().canEdit,
          accessibleName: `Editar ${site.name}`,
        } satisfies ButtonArgs,
        edit: editing?.siteId === site.id ? SiteListComponent.editOf(editing) : null,
      })) ?? null
    );
  });

  /** The field, the message and the buttons of the site being renamed. */
  private static editOf(editing: SiteEditArgs) {
    return {
      nameArgs: {
        id: `site-name-${editing.siteId}`,
        label: 'Nombre de la sede',
        type: 'text',
        value: editing.name,
        autocomplete: 'off',
        error: editing.nameError,
      } satisfies FormFieldArgs,
      errorMessage: editing.errorMessage,
      saveArgs: {
        label: 'Guardar',
        type: 'submit',
        disabled: !editing.canSave,
        busy: editing.saving,
        busyLabel: 'Guardando…',
      } satisfies ButtonArgs,
      cancelArgs: {
        label: 'Cancelar',
        type: 'button',
        look: 'outline-secondary',
        disabled: editing.saving,
      } satisfies ButtonArgs,
    };
  }

  protected startEdit(site: Site): void {
    this.edit.emit(site);
  }

  protected changeName(name: string): void {
    this.editNameChange.emit(name);
  }

  /** The page decides whether to save; the browser never sends the form by itself. */
  protected submitForm(event: Event): void {
    event.preventDefault();
    this.save.emit();
  }

  protected cancelEdit(): void {
    this.editCancel.emit();
  }
}
