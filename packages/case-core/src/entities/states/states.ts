import { AnyCaseMatcherOrData } from '@contract-case/case-plugin-dsl-types';
import {
  NameOnlyState,
  SETUP_NAMED_STATE,
  SETUP_VARIABLE_STATE,
  StateWithVariables,
} from './types';

export const state = (
  name: string,
  variables?: Record<string, AnyCaseMatcherOrData>,
): NameOnlyState | StateWithVariables =>
  variables
    ? {
        '_case:state:type': SETUP_VARIABLE_STATE,
        stateName: name,
        variables,
      }
    : {
        '_case:state:type': SETUP_NAMED_STATE,
        stateName: name,
      };
