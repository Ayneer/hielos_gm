import { PasswordRule } from './password-rule.model';

describe('FR-ACC-002 PasswordRule', () => {
  it('FR-ACC-002 has one value per rule of the password policy, in the order they are shown', () => {
    expect(Object.values(PasswordRule)).toEqual([
      'LENGTH',
      'CAPITAL_LETTER',
      'SMALL_LETTER',
      'DIGIT',
      'SPECIAL_CHARACTER',
    ]);
  });
});
