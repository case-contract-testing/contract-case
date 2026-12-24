import { describe, it, expect } from 'vitest';
import {
  inState,
  willCallFunction,
  FunctionExecutorConfig,
  defineContract,
} from './index.js';

// This makes sure that state handlers don't interfere with each other, by
// setting the same kind of state repeatedly, with different values
const VALUES = Array.from({ length: 23 }, (_, n) => n);

describe('repeated states', () => {
  defineContract(
    {
      consumerName: 'repeated state caller',
      providerName: 'repeated state implementer',
      // This contract isn't published to the broker, so the verification
      // uses the contract written locally
      publish: false,
    },
    (contract) => {
      describe('[CORE-STATE-12] many states do not interfere', () => {
        VALUES.forEach((n) => {
          it(`[CORE-STATE-12] returns ${n} when the value is ${n}`, () =>
            contract.runInteraction(
              {
                states: [inState(`The value is ${n}`)],
                definition: willCallFunction({
                  arguments: [],
                  returnValue: n,
                  functionName: 'getValue',
                }),
              },
              {
                trigger: async (setup: FunctionExecutorConfig) =>
                  setup.getFunction(setup.mock.functionHandle)(),
                testResponse: (returnValue) => {
                  expect(returnValue).toEqual(n);
                },
              },
            ));
        });
      });
    },
  );
});
