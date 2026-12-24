import { describe, it, beforeAll } from 'vitest';
import {
  anyInteger,
  defineContract,
  shapedLike,
  stringContaining,
  willReceiveFunctionCall,
  willReceiveFunctionCallAndThrow,
  willReceiveNamedArgumentsToFunctionCall,
  willReceiveNamedArgumentsToFunctionCallAndThrow,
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

        it('[FN-ID-01] function with no arguments', () =>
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

        it('[FN-ID-02] function with literal arguments', () =>
          contract.runInteraction({
            definition: willReceiveFunctionCall({
              arguments: ['example', 2],
              returnValue: 'example2',
              functionName: FUNCTION_WITH_ARG_HANDLE,
            }),
          }));
      });
      describe('function with a matcher argument', () => {
        const PAGE_NUMBERS_HANDLE = 'PAGE NUMBERS';
        beforeAll(() => {
          contract.registerFunction(
            PAGE_NUMBERS_HANDLE,
            (n: number) => `${n} pages`,
          );
        });

        it('[FN-ID-03] matcher argument, invocation name', () =>
          contract.runInteraction({
            definition: willReceiveNamedArgumentsToFunctionCall({
              invocationName: 'page message',
              arguments: [anyInteger(2)],
              returnValue: '2 pages',
              functionName: PAGE_NUMBERS_HANDLE,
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

        it('[FN-ID-04] function that throws', () =>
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

        it('[FN-ID-05] function that throws error internals', () =>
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
      describe('named invocation', () => {
        const NAMED_ARGS_HANDLE = 'NAMED ARGS FUNCTION';
        const NAMED_ARGS_THROWING_HANDLE = 'NAMED ARGS THROWING FUNCTION';
        beforeAll(() => {
          contract.registerFunction(
            NAMED_ARGS_HANDLE,
            ({ name, count }: { name: string; count: number }) =>
              `${name}${count}`,
          );
          contract.registerFunction(NAMED_ARGS_THROWING_HANDLE, () => {
            throw new CustomError('something went wrong');
          });
        });

        it('[FN-ID-06] returns successfully', () =>
          contract.runInteraction({
            definition: willReceiveNamedArgumentsToFunctionCall({
              invocationName: 'named args with name and count',
              arguments: [{ name: 'example', count: anyInteger(2) }],
              returnValue: 'example2',
              functionName: NAMED_ARGS_HANDLE,
            }),
          }));

        it('[FN-ID-07] throws', () =>
          contract.runInteraction({
            definition: willReceiveNamedArgumentsToFunctionCallAndThrow({
              invocationName: 'named args with name',
              arguments: [{ name: 'example' }],
              errorClassName: 'CustomError',
              message: stringContaining('went wrong', 'something went wrong'),
              functionName: NAMED_ARGS_THROWING_HANDLE,
            }),
          }));
      });
      describe('registered function arities', () => {
        // [FN-ID-08] In JS, registered functions are variadic: registerFunction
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
          it(`[FN-ID-08] registered function with ${args.length} arguments`, () =>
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
