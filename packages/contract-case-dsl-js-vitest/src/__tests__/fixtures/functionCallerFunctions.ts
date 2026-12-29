import type { ContractVerifier, StateHandlers } from '../../index.js';
import { CustomError } from './CustomError.js';
import { ErrorWithInternals } from './ErrorWithInternals.js';

/**
 * The function that each FN-CD case calls, and the state handlers for
 * FN-CD-06, for verifying the function caller contract
 */
export const makeFunctionCallerFunctions = (): {
  stateHandlers: StateHandlers;
  registerAll: (verifier: ContractVerifier) => void;
} => {
  // The key-value store that backs the keyValueStore function (FN-CD-06)
  let store: Map<string, string> | undefined;

  const stateHandlers: StateHandlers = {
    'The map is not null': () => {
      store = new Map();
    },
    "The key 'foo' is set to 'bar'": () => {
      store?.set('foo', 'bar');
    },
  };

  const registerAll = (verifier: ContractVerifier) => {
    verifier.registerFunction('zeroArgs', () => null);
    verifier.registerFunction('concatenate', (a, b) => `${a}${b}`);
    verifier.registerFunction('pageNumbers', (n: number) => `${n} pages`);
    verifier.registerFunction(
      'containsBanana',
      ({ one }: { one: unknown[] }) => {
        const hasBanana = one.some(
          (item) =>
            typeof item === 'object' && item !== null && 'banana' in item,
        );
        if (!hasBanana) {
          throw new Error('There was no banana');
        }
      },
    );
    // Returns b: 10, not the example 2, which proves the matcher is used
    verifier.registerFunction('complexReturn', () => ({
      a: { b: 10 },
      c: 'd',
    }));
    verifier.registerFunction('keyValueStore', (key: string) => {
      if (store === undefined) {
        throw new Error('The map is null');
      }
      return store.get(key);
    });
    verifier.registerFunction('throwsError', () => {
      throw new CustomError('The message is ignored');
    });
    // Throws code 456 and a different detail, which proves that only the
    // shape of the errorInternals is checked
    verifier.registerFunction('throwsErrorWithInternals', () => {
      throw new ErrorWithInternals(
        'The message is ignored',
        456,
        'but the errorInternals shape is checked',
      );
    });
    verifier.registerFunction(
      'namedArgs',
      ({ name, count }: { name: string; count: number }) => `${name}${count}`,
    );
    // These return different values from the examples, which proves the
    // matchers are used
    verifier.registerFunction(
      'describeValues',
      (...values: unknown[]) => `The values were ${values.join(' ')}`,
    );
    verifier.registerFunction('total', (numbers: number[], items: string[]) => [
      numbers.reduce((acc, curr) => acc + curr, 0),
      `${items.length} items`,
      'arrayStartsWith allows more items after the ones it expects',
    ]);
    verifier.registerFunction(
      'countKeys',
      (counts: Record<string, number>) => ({
        count: Object.keys(counts).length,
      }),
    );
    // A different message from the example, which proves the matcher is used
    verifier.registerFunction('namedArgsThrows', () => {
      throw new CustomError('This went wrong');
    });
  };

  return { stateHandlers, registerAll };
};
