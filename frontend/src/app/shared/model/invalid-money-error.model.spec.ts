import { InvalidMoneyError } from './invalid-money-error.model';

describe('NFR-DATA-001 InvalidMoneyError reports an invalid amount', () => {
  it('NFR-DATA-001 is an Error with its own name and the given message', () => {
    const error = new InvalidMoneyError('Invalid money format "12.345"');

    expect(error).toBeInstanceOf(Error);
    expect(error).toBeInstanceOf(InvalidMoneyError);
    expect(error.name).toBe('InvalidMoneyError');
    expect(error.message).toBe('Invalid money format "12.345"');
  });
});
