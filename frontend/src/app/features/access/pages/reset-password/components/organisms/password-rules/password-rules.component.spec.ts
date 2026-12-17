import { Component, signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { PasswordRulesArgs } from '../../../arguments/password-rules.args';
import { PasswordRule } from '../../../../../shared/model/password-rule.model';
import { PasswordRulesComponent } from './password-rules.component';

// FR-ACC-002: the list of password rules, marked while the user types.

@Component({
  imports: [PasswordRulesComponent],
  template: '<app-password-rules [args]="args()" />',
})
class PasswordRulesHostComponent {
  readonly args = signal<PasswordRulesArgs>({ id: 'rules', unmetRules: [] });
}

function render(unmetRules: PasswordRule[]): HTMLElement {
  const fixture = TestBed.createComponent(PasswordRulesHostComponent);
  fixture.componentInstance.args.set({ id: 'password-rules', unmetRules });
  fixture.detectChanges();
  return fixture.nativeElement as HTMLElement;
}

function items(element: HTMLElement): HTMLElement[] {
  return Array.from(element.querySelectorAll('li'));
}

describe('FR-ACC-002 PasswordRulesComponent', () => {
  it('FR-ACC-002 lists every rule in Spanish, in order', () => {
    const element = render(Object.values(PasswordRule));

    expect(element.querySelector('ul')?.id).toBe('password-rules');
    expect(element.querySelector('ul')?.getAttribute('aria-label')).toBe('Reglas de la contraseña');
    expect(
      items(element).map((item) => item.querySelector('.app-rule-text')?.textContent?.trim()),
    ).toEqual([
      'Entre 8 y 128 caracteres',
      'Una letra mayúscula',
      'Una letra minúscula',
      'Un número',
      'Un carácter especial, como - ! # o un espacio',
    ]);
  });

  it('FR-ACC-002 marks the rules that are met and tells screen readers which ones are missing', () => {
    const element = render([PasswordRule.DIGIT]);

    expect(items(element).map((item) => item.dataset['met'])).toEqual([
      'true',
      'true',
      'true',
      'false',
      'true',
    ]);
    expect(items(element)[0].querySelector('.visually-hidden')?.textContent?.trim()).toBe(
      'Cumple:',
    );
    expect(items(element)[3].querySelector('.visually-hidden')?.textContent?.trim()).toBe('Falta:');
  });
});
