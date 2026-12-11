import { describe, it, beforeAll } from 'vitest';
import {
  anyInteger,
  defineContract,
  shapedLike,
  willReceiveFunctionCall,
  willReceiveFunctionCallAndThrow,
} from './index.js';

import { CustomError } from './__tests__/fixtures/CustomError.js';
import { ErrorWithInternals } from './__tests__/fixtures/ErrorWithInternals.js';

describe('function receiver', () => {
  defineContract(
    {
      consumerName: 'function execution',
      providerName: 'function definer',
      // logLevel: 'maintainerDebug',
      //     changedContracts: 'OVERWRITE',
      // Usually you will not need to provide a filename
    },
    (contract) => {
      describe('function with no args', () => {
        // This string can be anything you like, as long as it's the same when
        // registering the function, and executing the test
        const NO_ARG_FUNCTION_HANDLE = 'NO ARG FUNCTION';
        beforeAll(() => {
          contract.registerFunction(NO_ARG_FUNCTION_HANDLE, () => {});
        });

        it('[FI-01] function with no arguments', () =>
          contract.runInteraction({
            definition: willReceiveFunctionCall({
              arguments: [],
              returnValue: null,
              functionName: NO_ARG_FUNCTION_HANDLE,
            }),
          }));
      });
      describe('function with args', () => {
        // This string can be anything you like, as long as it's the same when
        // registering the function, and executing the test
        const FUNCTION_WITH_ARG_HANDLE = 'HAS ARGS FUNCTION';
        beforeAll(() => {
          contract.registerFunction(
            FUNCTION_WITH_ARG_HANDLE,
            (s: string, n: number) => `${s}${n}`,
          );
        });

        it('[FI-02] function with literal arguments', () =>
          contract.runInteraction({
            definition: willReceiveFunctionCall({
              arguments: ['example', 2],
              returnValue: 'example2',
              functionName: FUNCTION_WITH_ARG_HANDLE,
            }),
          }));
      });
      describe('function with a matcher argument and an invocation name', () => {
        const PAGE_NUMBERS_HANDLE = 'PAGE NUMBERS';
        beforeAll(() => {
          contract.registerFunction(
            PAGE_NUMBERS_HANDLE,
            (n: number) => `${n} pages`,
          );
        });

        it('[FI-03] matcher argument, invocation name', () =>
          contract.runInteraction({
            definition: willReceiveFunctionCall({
              arguments: [anyInteger(2)],
              returnValue: '2 pages',
              functionName: PAGE_NUMBERS_HANDLE,
              invocationName: 'page message',
            }),
          }));
      });
      describe('function that throws', () => {
        const THROWING_FUNCTION_HANDLE = 'THROWING FUNCTION';
        beforeAll(() => {
          contract.registerFunction(THROWING_FUNCTION_HANDLE, () => {
            throw new CustomError('Oh no');
          });
        });

        it('[FI-04] function that throws', () =>
          contract.runInteraction({
            definition: willReceiveFunctionCallAndThrow({
              arguments: [],
              errorClassName: 'CustomError',
              functionName: THROWING_FUNCTION_HANDLE,
            }),
          }));
      });
      describe('function that throws with error internals', () => {
        const THROWING_WITH_INTERNALS_HANDLE =
          'THROWING FUNCTION WITH ERROR INTERNALS';
        beforeAll(() => {
          contract.registerFunction(THROWING_WITH_INTERNALS_HANDLE, () => {
            throw new ErrorWithInternals('Oh no', 123, 'some detail');
          });
        });

        it('[FI-05] function that throws error internals', () =>
          contract.runInteraction({
            definition: willReceiveFunctionCallAndThrow({
              arguments: [],
              errorClassName: 'ErrorWithInternals',
              errorInternals: shapedLike({ code: 123, detail: 'some detail' }),
              responseName:
                'throwing an ErrorWithInternals with error internals',
              functionName: THROWING_WITH_INTERNALS_HANDLE,
            }),
          }));
      });
      describe('registered function arities', () => {
        // [FI-08] In JS, registered functions are variadic: registerFunction
        // takes a single (...args) => any signature rather than one overload
        // per arity. So this covers 0 to 3 arguments, each echoing its
        // arguments joined with commas.
        const arities: Array<{ handle: string; args: string[] }> = [
          { handle: 'ARITY 0 FUNCTION', args: [] },
          { handle: 'ARITY 1 FUNCTION', args: ['a'] },
          { handle: 'ARITY 2 FUNCTION', args: ['a', 'b'] },
          { handle: 'ARITY 3 FUNCTION', args: ['a', 'b', 'c'] },
        ];
        beforeAll(() => {
          arities.forEach(({ handle }) => {
            contract.registerFunction(handle, (...args: unknown[]) =>
              args.join(','),
            );
          });
        });

        arities.forEach(({ handle, args }) => {
          it(`[FI-08] registered function with ${args.length} arguments`, () =>
            contract.runInteraction({
              definition: willReceiveFunctionCall({
                arguments: args,
                returnValue: args.join(','),
                functionName: handle,
              }),
            }));
        });
      });
    },
  );
});
