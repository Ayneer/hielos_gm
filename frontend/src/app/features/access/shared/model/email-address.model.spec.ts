import { EmailAddress } from './email-address.model';

// FR-ACC-002: the email to recover a password, checked like the backend (EmailAddressValue) so
// that the screen does not send an address the backend would reject as INVALID_REQUEST.

describe('FR-ACC-002 EmailAddress', () => {
  it('FR-ACC-002 accepts an address with the form name@domain.tld, without spaces around', () => {
    expect(EmailAddress.isValid('ana@hielosgm.co')).toBe(true);
    expect(EmailAddress.isValid('  ana.perez@correo.hielosgm.co ')).toBe(true);
    expect(EmailAddress.normalize('  Ana@HielosGM.co ')).toBe('Ana@HielosGM.co');
  });

  it('FR-ACC-002 rejects an empty address or one without the form name@domain.tld', () => {
    for (const text of ['', '   ', 'ana', 'ana@', '@hielosgm.co', 'ana@hielosgm', 'ana@.co']) {
      expect(EmailAddress.isValid(text)).toBe(false);
    }
    expect(EmailAddress.isValid('ana perez@hielosgm.co')).toBe(false);
    expect(EmailAddress.isValid('ana@@hielosgm.co')).toBe(false);
  });

  it('FR-ACC-002 accepts up to 254 characters and rejects 255', () => {
    const domain = '@hielosgm.co';

    expect(EmailAddress.isValid(`${'a'.repeat(254 - domain.length)}${domain}`)).toBe(true);
    expect(EmailAddress.isValid(`${'a'.repeat(255 - domain.length)}${domain}`)).toBe(false);
  });
});
