import { Component, signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { ActionMenuArgs } from '../../../arguments/action-menu.args';
import { ActionMenuComponent } from './action-menu.component';

// FR-ORG-002 (ADR-008): the menu of three dots of a card. Its button opens and closes a list of
// actions; choosing one, pressing Escape, clicking outside or leaving it with the keyboard
// closes it. It only tells which action was chosen; the parent does it.

const actions: ActionMenuArgs = {
  id: 'actions-l-1',
  accessibleName: 'Acciones de Congelador 1',
  items: [
    { id: 'edit', label: 'Editar', icon: 'pencil' },
    { id: 'other', label: 'Otra', icon: 'pencil', disabled: true },
  ],
};

@Component({
  imports: [ActionMenuComponent],
  template: `<app-action-menu [args]="args()" (choose)="chosen.push($event)" />
    <button type="button" class="app-outside">Fuera</button>`,
})
class HostComponent {
  readonly args = signal<ActionMenuArgs>(actions);
  readonly chosen: string[] = [];
}

describe('FR-ORG-002 ActionMenuComponent', () => {
  function render() {
    const fixture = TestBed.createComponent(HostComponent);
    fixture.detectChanges();
    const element = fixture.nativeElement as HTMLElement;
    document.body.appendChild(element);
    const toggle = element.querySelector('#actions-l-1-button') as HTMLButtonElement;
    const items = () =>
      Array.from(element.querySelectorAll('#actions-l-1 button')) as HTMLButtonElement[];
    const press = (target: HTMLElement) => {
      target.click();
      fixture.detectChanges();
    };
    return { fixture, element, toggle, items, press };
  }

  afterEach(() => document.body.replaceChildren());

  it('FR-ORG-002 shows a button of three dots, named for screen readers and closed', () => {
    const { toggle, items } = render();

    expect(toggle.type).toBe('button');
    expect(toggle.getAttribute('aria-label')).toBe('Acciones de Congelador 1');
    expect(toggle.getAttribute('aria-expanded')).toBe('false');
    expect(toggle.getAttribute('aria-controls')).toBeNull();
    expect(toggle.querySelector('i.bi.bi-three-dots-vertical')?.getAttribute('aria-hidden')).toBe(
      'true',
    );
    expect(items()).toEqual([]);
  });

  it('FR-ORG-002 opens the actions with their icons and puts the focus on the first', async () => {
    const { fixture, toggle, items, press } = render();

    press(toggle);
    await fixture.whenStable();

    expect(toggle.getAttribute('aria-expanded')).toBe('true');
    expect(toggle.getAttribute('aria-controls')).toBe('actions-l-1');
    expect(items().map((item) => [item.textContent?.trim(), item.disabled])).toEqual([
      ['Editar', false],
      ['Otra', true],
    ]);
    expect(items()[0].querySelector('i.bi.bi-pencil')).not.toBeNull();
    expect(document.activeElement).toBe(items()[0]);
  });

  it('FR-ORG-002 closes with the same button', () => {
    const { toggle, items, press } = render();

    press(toggle);
    press(toggle);

    expect(items()).toEqual([]);
  });

  it('FR-ORG-002 tells the chosen action, closes and gives the focus back to its button', () => {
    const { fixture, toggle, items, press } = render();
    press(toggle);

    press(items()[0]);

    expect(fixture.componentInstance.chosen).toEqual(['edit']);
    expect(items()).toEqual([]);
    expect(document.activeElement).toBe(toggle);
  });

  it('FR-ORG-002 closes with Escape and gives the focus back to its button', () => {
    const { fixture, toggle, items, press } = render();
    press(toggle);

    items()[0].dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true }));
    fixture.detectChanges();

    expect(items()).toEqual([]);
    expect(document.activeElement).toBe(toggle);
    expect(fixture.componentInstance.chosen).toEqual([]);
  });

  it('FR-ORG-002 closes with a click outside, but not with a click inside', () => {
    const { fixture, element, toggle, items, press } = render();
    press(toggle);

    element
      .querySelector('#actions-l-1')
      ?.dispatchEvent(new MouseEvent('click', { bubbles: true }));
    fixture.detectChanges();
    expect(items().length).toBe(2);

    press(element.querySelector('.app-outside') as HTMLElement);
    expect(items()).toEqual([]);
  });

  it('FR-ORG-002 closes when the focus leaves it, but not when it moves inside', () => {
    const { fixture, element, toggle, items, press } = render();
    press(toggle);
    const leave = (relatedTarget: Element | null) => {
      items()[0].dispatchEvent(new FocusEvent('focusout', { bubbles: true, relatedTarget }));
      fixture.detectChanges();
    };

    leave(toggle);
    expect(items().length).toBe(2);

    leave(element.querySelector('.app-outside'));
    expect(items()).toEqual([]);
  });
});
