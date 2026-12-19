import { ComponentFixture, TestBed } from '@angular/core/testing';
import { SiteEditArgs } from '../../../arguments/site-edit.args';
import { SiteListArgs } from '../../../arguments/site-list.args';
import { Site } from '../../../model/site.model';
import { SiteStatus } from '../../../model/site-status.model';
import { SiteListComponent } from './site-list.component';

// FR-ORG-003: organism with the sites of the organization, each with its state and Edit. The
// site being edited shows its name in a field, with Save and Cancel. The page keeps the state.

const main = new Site('s-1', 'Sede principal', SiteStatus.ACTIVE, 0);
const north = new Site('s-2', 'Sede norte', SiteStatus.ACTIVE, 2);

const base: SiteListArgs = { sites: [main, north], loading: false, editing: null, canEdit: true };
const editing: SiteEditArgs = {
  siteId: 's-1',
  name: 'Sede centro',
  nameError: null,
  errorMessage: null,
  canSave: true,
  saving: false,
};

describe('FR-ORG-003 SiteListComponent', () => {
  let fixture: ComponentFixture<SiteListComponent>;
  let element: HTMLElement;

  function render(args: Partial<SiteListArgs>): void {
    fixture.componentRef.setInput('args', { ...base, ...args });
    fixture.detectChanges();
  }

  function rows(): HTMLElement[] {
    return Array.from(element.querySelectorAll('li'));
  }

  function button(name: string): HTMLButtonElement | undefined {
    return Array.from(element.querySelectorAll('button')).find(
      (candidate) =>
        (candidate.getAttribute('aria-label') ?? candidate.textContent?.trim()) === name,
    );
  }

  beforeEach(() => {
    fixture = TestBed.createComponent(SiteListComponent);
    element = fixture.nativeElement as HTMLElement;
    render({});
  });

  it('FR-ORG-003 shows each site with its name and its state in Spanish', () => {
    const shown = rows().map((row) =>
      Array.from(row.querySelectorAll('span, button')).map((part) => part.textContent?.trim()),
    );

    expect(shown).toEqual([
      ['Sede principal', 'Activa', 'Editar'],
      ['Sede norte', 'Activa', 'Editar'],
    ]);
  });

  it('FR-ORG-003 says that it is loading before the first list arrives', () => {
    render({ sites: null, loading: true });

    expect(element.textContent).toContain('Cargando sedes…');
    expect(rows()).toEqual([]);
  });

  it('FR-ORG-003 shows nothing while the first list could not be read', () => {
    render({ sites: null, loading: false });

    expect(element.textContent?.trim()).toBe('');
  });

  it('FR-ORG-003 says that there are no sites yet', () => {
    render({ sites: [] });

    expect(element.textContent).toContain('Aún no hay sedes. Crea la primera con el formulario.');
  });

  it('FR-ORG-003 asks to edit the chosen site, with its name for screen readers', () => {
    const chosen: Site[] = [];
    fixture.componentInstance.edit.subscribe((site) => chosen.push(site));

    button('Editar Sede norte')?.click();

    expect(chosen).toEqual([north]);
  });

  it('FR-ORG-003 disables Edit while the page does not allow it', () => {
    render({ canEdit: false });

    expect(button('Editar Sede principal')?.disabled).toBe(true);
    expect(button('Editar Sede norte')?.disabled).toBe(true);
  });

  describe('editing a site', () => {
    function nameInput(): HTMLInputElement {
      return element.querySelector('#site-name-s-1') as HTMLInputElement;
    }

    beforeEach(() => render({ editing }));

    it('FR-ORG-003 shows the name being edited in a field instead of the row', () => {
      expect(nameInput().value).toBe('Sede centro');
      expect(element.querySelector('label[for="site-name-s-1"]')?.textContent?.trim()).toBe(
        'Nombre de la sede',
      );
      expect(button('Editar Sede principal')).toBeUndefined();
      expect(button('Editar Sede norte')).toBeDefined();
    });

    it('FR-ORG-003 tells each change of the name', () => {
      const names: string[] = [];
      fixture.componentInstance.editNameChange.subscribe((name) => names.push(name));

      nameInput().value = 'Sede sur';
      nameInput().dispatchEvent(new Event('input'));

      expect(names).toEqual(['Sede sur']);
    });

    it('FR-ORG-003 asks to save without letting the browser send the form', () => {
      let asked = 0;
      fixture.componentInstance.save.subscribe(() => asked++);

      const submit = new Event('submit', { cancelable: true });
      element.querySelector('form')?.dispatchEvent(submit);

      expect(asked).toBe(1);
      expect(submit.defaultPrevented).toBe(true);
    });

    it('FR-ORG-003 asks to cancel', () => {
      let asked = 0;
      fixture.componentInstance.editCancel.subscribe(() => asked++);

      button('Cancelar')?.click();

      expect(asked).toBe(1);
    });

    it('FR-ORG-003 disables Save when the page does not allow it and shows that it is saving', () => {
      render({ editing: { ...editing, canSave: false } });
      expect(button('Guardar')?.disabled).toBe(true);

      render({ editing: { ...editing, saving: true } });
      expect(button('Guardando…')?.getAttribute('aria-busy')).toBe('true');
      expect(button('Cancelar')?.disabled).toBe(true);
    });

    it('FR-ORG-003 shows the error of the name under it and the error of the edit apart', () => {
      render({ editing: { ...editing, nameError: 'Ya existe una sede con ese nombre.' } });
      expect(element.querySelector('#site-name-s-1-error')?.textContent?.trim()).toBe(
        'Ya existe una sede con ese nombre.',
      );

      render({ editing: { ...editing, errorMessage: 'No tienes permiso para esta acción.' } });
      expect(element.querySelector('[role="alert"]')?.textContent?.trim()).toBe(
        'No tienes permiso para esta acción.',
      );
    });
  });
});
