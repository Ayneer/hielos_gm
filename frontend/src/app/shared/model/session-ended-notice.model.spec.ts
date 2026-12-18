import { SessionEndedNotice } from './session-ended-notice.model';

// FR-ACC-003: when the session ends by itself, the sign-in page shows why, with the detail of the
// backend that travels in the state of the navigation.
describe('FR-ACC-003 SessionEndedNotice travels in the state of the navigation', () => {
  const message = 'Tu sesión terminó. Inicia sesión de nuevo.';

  it('FR-ACC-003 reads back the message it put in the state', () => {
    expect(SessionEndedNotice.read(SessionEndedNotice.state(message))).toBe(message);
  });

  it.each<{ description: string; state: unknown }>([
    { description: 'no state', state: undefined },
    { description: 'a null state', state: null },
    { description: 'a state that is not an object', state: 'texto' },
    { description: 'a state without the notice', state: { other: 'valor' } },
    { description: 'a notice that is not text', state: { sessionEndedMessage: 42 } },
    { description: 'an empty notice', state: { sessionEndedMessage: '  ' } },
  ])('FR-ACC-003 finds no notice in $description', ({ state }) => {
    expect(SessionEndedNotice.read(state)).toBeNull();
  });
});
