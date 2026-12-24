import { matchVariablesByType } from './matchVariablesByType';
import { state } from './states';

const byType = (child: unknown) => ({
  '_case:matcher:type': '_case:CascadingContext',
  '_case:matcher:child': child,
  '_case:context:matchBy': 'type',
});

describe('matchVariablesByType', () => {
  it('leaves states without variables alone', () => {
    expect(matchVariablesByType(state('Server is up'))).toEqual(
      state('Server is up'),
    );
  });

  it.each([
    ['a string', '123'],
    ['null', null],
    ['an array', ['a']],
    ['an object', { a: 1 }],
  ])('matches %s by type', (_, value) => {
    expect(matchVariablesByType(state('A value exists', { value }))).toEqual(
      state('A value exists', { value: byType(value) }),
    );
  });

  it('leaves variables that are already matchers alone', () => {
    const alreadyMatchers = state('A value exists', {
      byType: byType('123'),
      exact: { ...byType('123'), '_case:context:matchBy': 'exact' },
    });

    expect(matchVariablesByType(alreadyMatchers)).toEqual(alreadyMatchers);
  });
});
