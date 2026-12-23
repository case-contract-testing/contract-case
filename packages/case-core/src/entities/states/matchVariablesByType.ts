import { isCaseNode } from '@contract-case/case-plugin-base';
import { CASCADING_CONTEXT_MATCHER_TYPE } from '@contract-case/case-entities-internal';
import { AnyState, SETUP_VARIABLE_STATE } from './types';

/**
 * Makes each of a state's variables match by type, unless it's already a matcher.
 *
 * This is what lets a state handler return a different value from the one in
 * the contract (eg, the ID of a user that it just created). It's done here so
 * that the language DSLs don't each need to do it.
 *
 * @param state - the state, as it came from the DSL
 * @returns the state to use in the contract
 */
export const matchVariablesByType = (state: AnyState): AnyState =>
  state['_case:state:type'] === SETUP_VARIABLE_STATE
    ? {
        ...state,
        variables: Object.fromEntries(
          Object.entries(state.variables).map(([name, value]) => [
            name,
            isCaseNode(value)
              ? value
              : {
                  '_case:matcher:type': CASCADING_CONTEXT_MATCHER_TYPE,
                  '_case:matcher:child': value,
                  '_case:context:matchBy': 'type',
                },
          ]),
        ),
      }
    : state;
