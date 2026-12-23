import {
  NameOnlyState,
  SETUP_VARIABLE_STATE,
  StateWithVariables,
} from '@contract-case/case-plugin-dsl-types';
import { CASCADING_CONTEXT_MATCHER_TYPE } from '@contract-case/case-entities-internal';
import { ShapedLike } from '../matchers/modifiers';
import { InState, InStateWithVariables } from '.';

describe('state descriptors', () => {
  describe('InState', () => {
    it('compiles', () => {
      const a: NameOnlyState = new InState('foo');
      expect(a).not.toBe(null);
    });
  });

  describe('InStateWithVariables', () => {
    it('compiles', () => {
      const a: StateWithVariables = new InStateWithVariables('foo', { a: 'b' });
      expect(a).not.toBe(null);
    });

    it('matches plain variables by type', () => {
      expect(
        JSON.parse(
          JSON.stringify(
            new InStateWithVariables('foo', { userId: '123', nothing: null }),
          ),
        ),
      ).toEqual({
        '_case:state:type': SETUP_VARIABLE_STATE,
        stateName: 'foo',
        variables: {
          userId: {
            '_case:matcher:type': CASCADING_CONTEXT_MATCHER_TYPE,
            '_case:matcher:child': '123',
            '_case:context:matchBy': 'type',
          },
          nothing: {
            '_case:matcher:type': CASCADING_CONTEXT_MATCHER_TYPE,
            '_case:matcher:child': null,
            '_case:context:matchBy': 'type',
          },
        },
      });
    });

    it('leaves variables that are already matchers alone', () => {
      const userId = new ShapedLike('123');

      expect(new InStateWithVariables('foo', { userId }).variables).toEqual({
        userId,
      });
    });
  });
});
