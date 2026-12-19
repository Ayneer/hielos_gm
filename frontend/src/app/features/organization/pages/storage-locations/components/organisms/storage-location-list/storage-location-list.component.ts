// FR-ORG-002: organism with the storage locations of the active site as cards (choice of the
// owner, 2026-12-19). Each card has the name, the capacity in Colombian format and its unit, a menu
// of three dots with its actions (today Edit) and a bar of what is stored against the capacity:
// green, amber from 80 %, and red with a warning when it exceeds it, because the capacity is a
// reference and not a limit (SPEC). What is stored comes with the inventory (FR-INV-004); until
// then the page gives none and every storage location shows 0. The page keeps the state and
// decides what to do.

import { Component, computed, input, output } from '@angular/core';
import { ActionMenuArgs } from '../../../../../../../shared/arguments/action-menu.args';
import { ActionMenuComponent } from '../../../../../../../shared/components/molecules/action-menu/action-menu.component';
import { StorageLocationListArgs } from '../../../arguments/storage-location-list.args';
import { InventoryUnit } from '../../../model/inventory-unit.model';
import { StorageCapacity } from '../../../model/storage-capacity.model';
import { StorageLocation } from '../../../model/storage-location.model';
import { StorageUsage } from '../../../model/storage-usage.model';

@Component({
  imports: [ActionMenuComponent],
  selector: 'app-storage-location-list',
  templateUrl: './storage-location-list.component.html',
  styleUrl: './storage-location-list.component.scss',
})
export class StorageLocationListComponent {
  /** The unit of a storage location in Spanish (NFR-UX-001). */
  private static readonly UNIT_LABELS: Readonly<Record<InventoryUnit, string>> = {
    [InventoryUnit.KG]: 'kg',
  };

  /** The Bootstrap color of the bar for each level of use. */
  private static readonly BAR_TONES: Readonly<Record<StorageUsage['level'], string>> = {
    normal: 'bg-success',
    'near-full': 'bg-warning',
    over: 'bg-danger',
  };

  readonly args = input.required<StorageLocationListArgs>();
  readonly edit = output<StorageLocation>();

  /** The cards of the storage locations, or null until the first list arrives. */
  protected readonly cards = computed(
    () => this.args().locations?.map((location) => this.cardOf(location)) ?? null,
  );

  protected chooseAction(location: StorageLocation): void {
    this.edit.emit(location);
  }

  private cardOf(location: StorageLocation) {
    const unit = StorageLocationListComponent.UNIT_LABELS[location.inventoryUnit];
    const amount = (apiValue: string) => `${StorageCapacity.format(apiValue)} ${unit}`;
    const stored = this.args().stored[location.id] ?? '0';
    const usage = StorageUsage.of(stored, location.capacity);
    const used = `${amount(stored)} de ${amount(location.capacity)}`;
    const over = usage.level === 'over';
    return {
      location,
      capacityLabel: `Capacidad ${amount(location.capacity)}`,
      usedLabel: used,
      percentLabel: `${usage.percent} %`,
      barPercent: usage.barPercent,
      barTone: StorageLocationListComponent.BAR_TONES[usage.level],
      barText: `${used}, ${usage.percent} %`,
      over,
      roomLabel: over
        ? `Supera la capacidad en ${amount(usage.gap)}`
        : `Quedan ${amount(usage.gap)}`,
      menuArgs: {
        id: `storage-location-actions-${location.id}`,
        accessibleName: `Acciones de ${location.name}`,
        items: [{ id: 'edit', label: 'Editar', icon: 'pencil', disabled: !this.args().canEdit }],
      } satisfies ActionMenuArgs,
    };
  }
}
