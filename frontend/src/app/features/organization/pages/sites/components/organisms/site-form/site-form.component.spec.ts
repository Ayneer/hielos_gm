import { ComponentFixture, TestBed } from '@angular/core/testing';
import { SiteFormArgs } from '../../../arguments/site-form.args';
import { SiteFormComponent } from './site-form.component';

// FR-ORG-003: organism with the form of a new site: its name, the message of a failure and
// Create. The page keeps the state and decides whether to create.

const base: SiteFormArgs = {
  name: '',
  nameError: null,
  errorMessage: null,
  canCreate: false,
  creating: false,
};

describe('FR-ORG-003 SiteFormComponent', () => {
  let fixture: ComponentFixture<SiteFormComponent>;
  let element: HTMLElement;

  function render(args: Partial<SiteFormArgs>): void {
    fixture.componentRef.setInput('args', { ...base, ...args });
    fixture.detectChanges();
  }

  function nameInput(): HTMLInputElement {
    return element.querySelector('#new-site-name') as HTMLInputElement;
  }

  function createButton(): HTMLButtonElement {
    return element.querySelector('button[type="submit"]') as HTMLButtonElement;
  }

  beforeEach(() => {
    fixture = TestBed.createComponent(SiteFormComponent);
    element = fixture.nativeElement as HTMLElement;
    render({});
  });

  it('FR-ORG-003 asks for the name of the new site', () => {
    expect(element.querySelector('label[for="new-site-name"]')?.textContent?.trim()).toBe(
      'Nombre de la nueva sede',
    );
    expect(createButton().textContent?.trim()).toBe('Crear sede');
  });

  it('FR-ORG-003 tells each change of the name', () => {
    const names: string[] = [];
    fixture.componentInstance.nameChange.subscribe((name) => names.push(name));

    nameInput().value = 'Sede norte';
    nameInput().dispatchEvent(new Event('input'));

    expect(names).toEqual(['Sede norte']);
  });

  it('FR-ORG-003 asks to create without letting the browser send the form', () => {
    let asked = 0;
    fixture.componentInstance.create.subscribe(() => asked++);
    render({ name: 'Sede norte', canCreate: true });

    const submit = new Event('submit', { cancelable: true });
    element.querySelector('form')?.dispatchEvent(submit);

    expect(asked).toBe(1);
    expect(submit.defaultPrevented).toBe(true);
  });

  it('FR-ORG-003 disables Create when the page does not allow it', () => {
    expect(createButton().disabled).toBe(true);

    render({ name: 'Sede norte', canCreate: true });
    expect(createButton().disabled).toBe(false);
  });

  it('FR-ORG-003 shows that it is creating', () => {
    render({ name: 'Sede norte', creating: true });

    expect(createButton().textContent?.trim()).toBe('Creando…');
    expect(createButton().getAttribute('aria-busy')).toBe('true');
  });

  it('FR-ORG-003 shows the error of the name under it and the error of the form apart', () => {
    render({ name: 'Sede principal', nameError: 'Ya existe una sede con ese nombre.' });

    expect(nameInput().getAttribute('aria-invalid')).toBe('true');
    expect(element.querySelector('#new-site-name-error')?.textContent?.trim()).toBe(
      'Ya existe una sede con ese nombre.',
    );
    expect(element.querySelector('[role="alert"]')).toBeNull();

    render({ name: 'Sede principal', errorMessage: 'No tienes permiso para esta acción.' });
    expect(element.querySelector('[role="alert"]')?.textContent?.trim()).toBe(
      'No tienes permiso para esta acción.',
    );
  });
});
