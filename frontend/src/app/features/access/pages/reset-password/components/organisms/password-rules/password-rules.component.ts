// FR-ACC-002: organism with the list of password rules. Each rule shows whether the typed password
// already meets it; screen readers hear "Cumple" or "Falta" before the rule.

import { Component, computed, input } from '@angular/core';
import { PasswordRulesArgs } from '../../../arguments/password-rules.args';
import { PasswordRule } from '../../../../../shared/model/password-rule.model';

@Component({
  selector: 'app-password-rules',
  templateUrl: './password-rules.component.html',
})
export class PasswordRulesComponent {
  private static readonly TEXTS: Record<PasswordRule, string> = {
    [PasswordRule.LENGTH]: 'Entre 8 y 128 caracteres',
    [PasswordRule.CAPITAL_LETTER]: 'Una letra mayúscula',
    [PasswordRule.SMALL_LETTER]: 'Una letra minúscula',
    [PasswordRule.DIGIT]: 'Un número',
    [PasswordRule.SPECIAL_CHARACTER]: 'Un carácter especial, como - ! # o un espacio',
  };

  readonly args = input.required<PasswordRulesArgs>();

  protected readonly rules = computed(() =>
    Object.values(PasswordRule).map((rule) => ({
      rule,
      text: PasswordRulesComponent.TEXTS[rule],
      met: !this.args().unmetRules.includes(rule),
    })),
  );
}
