import { NewPassword } from './new-password.model';
import { PasswordRule } from './password-rule.model';

// FR-ACC-002: the password rules of the backend (NewPasswordValue), checked while the user types:
// from 8 to 128 characters, with a capital letter, a small letter, a digit and a special character.

describe('FR-ACC-002 NewPassword', () => {
  it('FR-ACC-002 accepts a password that follows every rule', () => {
    expect(NewPassword.unmetRules('Hielo-2026')).toEqual([]);
    expect(NewPassword.of('Hielo-2026').password.reveal()).toBe('Hielo-2026');
  });

  it('FR-ACC-002 lists every rule an empty password breaks', () => {
    expect(NewPassword.unmetRules('')).toEqual([
      PasswordRule.LENGTH,
      PasswordRule.CAPITAL_LETTER,
      PasswordRule.SMALL_LETTER,
      PasswordRule.DIGIT,
      PasswordRule.SPECIAL_CHARACTER,
    ]);
  });

  it('FR-ACC-002 needs from 8 to 128 characters', () => {
    expect(NewPassword.unmetRules('Hiel-26')).toEqual([PasswordRule.LENGTH]);
    expect(NewPassword.unmetRules('Hielo-26')).toEqual([]);
    expect(NewPassword.unmetRules(`Hi-2${'a'.repeat(124)}`)).toEqual([]);
    expect(NewPassword.unmetRules(`Hi-2${'a'.repeat(125)}`)).toEqual([PasswordRule.LENGTH]);
  });

  it('FR-ACC-002 counts characters, not UTF-16 units, like the backend', () => {
    // Each 🧊 is one character made of two UTF-16 units.
    expect(NewPassword.unmetRules('Ab1🧊🧊🧊🧊')).toEqual([PasswordRule.LENGTH]);
    expect(NewPassword.unmetRules('Ab1🧊🧊🧊🧊🧊')).toEqual([]);
  });

  it('FR-ACC-002 needs a capital letter, a small letter and a digit', () => {
    expect(NewPassword.unmetRules('hielo-2026')).toEqual([PasswordRule.CAPITAL_LETTER]);
    expect(NewPassword.unmetRules('HIELO-2026')).toEqual([PasswordRule.SMALL_LETTER]);
    expect(NewPassword.unmetRules('Hielo-dos-mil')).toEqual([PasswordRule.DIGIT]);
  });

  it('FR-ACC-002 needs a special character, and the space counts as one', () => {
    expect(NewPassword.unmetRules('Hielo2026')).toEqual([PasswordRule.SPECIAL_CHARACTER]);
    expect(NewPassword.unmetRules('Hielo 2026')).toEqual([]);
  });

  it('FR-ACC-002 treats ñ and accented letters as letters, not as special characters', () => {
    expect(NewPassword.unmetRules('Ñandúes2026')).toEqual([PasswordRule.SPECIAL_CHARACTER]);
    expect(NewPassword.unmetRules('ÑANDÚ2026!')).toEqual([PasswordRule.SMALL_LETTER]);
    expect(NewPassword.unmetRules('ñandú2026!')).toEqual([PasswordRule.CAPITAL_LETTER]);
  });

  it('FR-ACC-002 refuses to build a password that breaks a rule', () => {
    expect(() => NewPassword.of('hielo')).toThrow(
      new Error('The password breaks the rules: LENGTH, CAPITAL_LETTER, DIGIT, SPECIAL_CHARACTER.'),
    );
  });

  it('FR-ACC-002 keeps the password masked, like RawPassword', () => {
    const password = NewPassword.of('Hielo-2026');

    expect(JSON.stringify(password)).not.toContain('Hielo-2026');
    expect(String(password.password)).toBe('***');
  });
});
