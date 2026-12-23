import { describe } from 'vitest';

import { verifyContract } from './boundaries/vitest/vitest.js';
import { StateHandlers } from './index.js';

import { CustomError } from './__tests__/fixtures/CustomError.js';
import { ErrorWithInternals } from './__tests__/fixtures/ErrorWithInternals.js';

describe('verification', () => {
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

  // [FN-IV-01] registers every FN-CD function on the verifier
  // [CORE-CFG-04] In JS, verifyContract takes a single config, so the state handlers
  // and throwOnFail are given in that (constructor) config, with no per-run config
  verifyContract(
    {
      providerName: 'function execution',
      throwOnFail: true,
      stateHandlers,
    },
    (verifier) => {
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
      verifier.registerFunction(
        'total',
        (numbers: number[], items: string[]) => [
          numbers.reduce((acc, curr) => acc + curr, 0),
          `${items.length} items`,
          'arrayStartsWith allows more items after the ones it expects',
        ],
      );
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
    },
  );
});
