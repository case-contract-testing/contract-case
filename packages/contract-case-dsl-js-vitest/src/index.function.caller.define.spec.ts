import { describe, it, expect } from 'vitest';
import {
  willCallFunction,
  willCallFunctionWithNamedArguments,
  willCallThrowingFunction,
  willCallThrowingFunctionWithNamedArguments,
  FunctionExecutorConfig,
  FunctionCompletedExceptionally,
  defineContract,
  shapedLike,
  and,
  anyBoolean,
  anyInteger,
  anyNull,
  anyNumber,
  anyString,
  arrayContains,
  arrayEachEntryMatches,
  arrayLength,
  arrayStartsWith,
  exactlyLike,
  namedMatch,
  objectEachKeyMatches,
  objectEachValueMatches,
  stringContaining,
  stringPrefix,
  withExample,
  inState,
} from './index.js';

describe('function executor', () => {
  defineContract(
    {
      consumerName: 'function caller',
      providerName: 'function execution',
      changedContracts: 'OVERWRITE',
    },
    (contract) => {
      describe('function with no args', () => {
        it('[FN-CD-01] returns null', () =>
          contract.runInteraction(
            {
              definition: willCallFunction({
                arguments: [],
                returnValue: null,
                functionName: 'zeroArgs',
              }),
            },
            {
              trigger: async (setup: FunctionExecutorConfig) =>
                setup.getFunction(setup.mock.functionHandle)(),
              testResponse: (returnValue) => {
                expect(returnValue).toEqual(null);
              },
            },
          ));
      });
      describe('function with two args', () => {
        it('[FN-CD-02] returns the concatenation of its arguments', () =>
          contract.runInteraction(
            {
              definition: willCallFunction({
                arguments: ['example', 2],
                returnValue: 'example2',
                functionName: 'concatenate',
              }),
            },
            {
              trigger: async (setup: FunctionExecutorConfig) =>
                setup.getFunction(setup.mock.functionHandle)('example', 2),
              testResponse: (returnValue: unknown) => {
                expect(returnValue).toEqual('example2');
              },
            },
          ));
      });
      describe('function with a matcher in an argument', () => {
        it('[FN-CD-03] matcher in an argument', () =>
          contract.runInteraction(
            {
              definition: willCallFunction({
                arguments: [anyInteger(2)],
                returnValue: '2 pages',
                functionName: 'pageNumbers',
              }),
            },
            {
              trigger: async (setup: FunctionExecutorConfig) =>
                setup.getFunction(setup.mock.functionHandle)(2),
              testResponse: (returnValue: unknown) => {
                expect(returnValue).toEqual('2 pages');
              },
            },
          ));
      });
      describe('function with a matcher nested inside an argument', () => {
        it('[FN-CD-04] matcher nested inside an argument', () =>
          contract.runInteraction(
            {
              definition: willCallFunction({
                arguments: [{ one: arrayContains({ banana: 'yellow' }) }],
                returnValue: namedMatch('void', anyNull()),
                // Without this, it clashes with the 'returns null' that is
                // generated for zeroArgs
                responseName: 'returns void',
                functionName: 'containsBanana',
              }),
            },
            {
              trigger: async (setup: FunctionExecutorConfig) =>
                setup.getFunction(setup.mock.functionHandle)({
                  one: ['one', 'two', { banana: 'yellow' }],
                }),
              testResponse: (returnValue: unknown) => {
                expect(returnValue).toEqual(null);
              },
            },
          ));
      });
      describe('function with a complex return value', () => {
        const returnValue = { a: { b: anyInteger(2) }, c: 'd' };

        it('[FN-CD-05] complex return value, stripMatchers', () =>
          contract.runInteraction(
            {
              definition: willCallFunction({
                arguments: [anyInteger(2)],
                returnValue,
                functionName: 'complexReturn',
              }),
            },
            {
              trigger: async (setup: FunctionExecutorConfig) =>
                setup.getFunction(setup.mock.functionHandle)(2),
              testResponse: (actual: unknown) => {
                expect(actual).toEqual({ a: { b: 2 }, c: 'd' });
                expect(actual).toEqual(contract.stripMatchers(returnValue));
              },
            },
          ));
      });
      describe('function with states', () => {
        it('[FN-CD-06] states on a function interaction', () =>
          contract.runInteraction(
            {
              states: [
                inState('The map is not null'),
                inState("The key 'foo' is set to 'bar'"),
              ],
              definition: willCallFunction({
                arguments: ['foo'],
                returnValue: 'bar',
                functionName: 'keyValueStore',
              }),
            },
            {
              trigger: async (setup: FunctionExecutorConfig) =>
                setup.getFunction(setup.mock.functionHandle)('foo'),
              testResponse: (returnValue: unknown) => {
                expect(returnValue).toEqual('bar');
              },
            },
          ));
      });
      describe('function that throws', () => {
        it('[FN-CD-07] function that throws', () =>
          contract.runRejectingInteraction(
            {
              definition: willCallThrowingFunction({
                arguments: [],
                errorClassName: 'CustomError',
                functionName: 'throwsError',
              }),
            },
            {
              trigger: async (setup: FunctionExecutorConfig) =>
                setup.getFunction(setup.mock.functionHandle)(),
              testErrorResponse: (e) => {
                expect(e).toBeInstanceOf(FunctionCompletedExceptionally);
                expect(
                  (e as FunctionCompletedExceptionally).errorClassName,
                ).toBe('CustomError');
              },
            },
          ));
      });
      describe('function that throws with error internals', () => {
        it('[FN-CD-08] throws with the example error internals', () =>
          contract.runRejectingInteraction(
            {
              definition: willCallThrowingFunction({
                arguments: ['example'],
                errorClassName: 'ErrorWithInternals',
                errorInternals: shapedLike({
                  code: 123,
                  detail: 'some detail',
                }),
                responseName:
                  'throwing an ErrorWithInternals with error internals',
                functionName: 'throwsErrorWithInternals',
              }),
            },
            {
              trigger: async (setup: FunctionExecutorConfig) =>
                setup.getFunction(setup.mock.functionHandle)('example'),
              testErrorResponse: (e) => {
                expect(e).toBeInstanceOf(FunctionCompletedExceptionally);
                const thrown = e as FunctionCompletedExceptionally;
                expect(thrown.errorClassName).toBe('ErrorWithInternals');
                // During definition, the mock throws the example error internals
                expect(thrown.errorInternals).toEqual({
                  code: 123,
                  detail: 'some detail',
                });
              },
            },
          ));
      });
      describe('named invocation', () => {
        it('[FN-CD-09] returns successfully', () =>
          contract.runInteraction(
            {
              definition: willCallFunctionWithNamedArguments({
                invocationName: 'named args with name and count',
                arguments: [{ name: 'example', count: anyInteger(2) }],
                returnValue: 'example2',
                functionName: 'namedArgs',
              }),
            },
            {
              trigger: async (setup: FunctionExecutorConfig) =>
                setup.getFunction(setup.mock.functionHandle)({
                  name: 'example',
                  count: 2,
                }),
              testResponse: (returnValue: unknown) => {
                expect(returnValue).toEqual('example2');
              },
            },
          ));

        it('[FN-CD-10] throws', () =>
          contract.runRejectingInteraction(
            {
              definition: willCallThrowingFunctionWithNamedArguments({
                invocationName: 'named args with name',
                arguments: [{ name: 'example' }],
                errorClassName: 'CustomError',
                message: stringContaining('went wrong', 'something went wrong'),
                functionName: 'namedArgsThrows',
              }),
            },
            {
              trigger: async (setup: FunctionExecutorConfig) =>
                setup.getFunction(setup.mock.functionHandle)({
                  name: 'example',
                }),
              testErrorResponse: (e) => {
                expect(e).toBeInstanceOf(FunctionCompletedExceptionally);
                expect(
                  (e as FunctionCompletedExceptionally).errorClassName,
                ).toBe('CustomError');
              },
            },
          ));
      });
      describe('function with primitive matchers', () => {
        it('[FN-CD-11] primitive matchers', () =>
          contract.runInteraction(
            {
              definition: willCallFunction({
                arguments: [anyBoolean(true), anyNumber(1.5), anyNull()],
                returnValue: and(
                  anyString('true 1.5 null'),
                  stringContaining('1.5', 'true 1.5 null'),
                ),
                functionName: 'describeValues',
              }),
            },
            {
              trigger: async (setup: FunctionExecutorConfig) =>
                setup.getFunction(setup.mock.functionHandle)(true, 1.5, null),
              testResponse: (returnValue: unknown) => {
                expect(returnValue).toEqual('true 1.5 null');
              },
            },
          ));
      });
      describe('function with array matchers', () => {
        it('[FN-CD-12] array matchers', () =>
          contract.runInteraction(
            {
              definition: willCallFunction({
                arguments: [
                  arrayEachEntryMatches(anyNumber(1), [1, 2, 3]),
                  withExample(arrayLength({ minLength: 1, maxLength: 3 }), [
                    'a',
                    'b',
                  ]),
                ],
                returnValue: arrayStartsWith([6, anyString('items')]),
                functionName: 'total',
              }),
            },
            {
              trigger: async (setup: FunctionExecutorConfig) =>
                setup.getFunction(setup.mock.functionHandle)(
                  [1, 2, 3],
                  ['a', 'b'],
                ),
              testResponse: (returnValue: unknown) => {
                expect(returnValue).toEqual([6, 'items']);
              },
            },
          ));
      });
      describe('function with object matchers', () => {
        it('[FN-CD-13] object matchers', () =>
          contract.runInteraction(
            {
              definition: willCallFunction({
                arguments: [
                  withExample(
                    and(
                      objectEachKeyMatches(stringPrefix('id-', anyString('1'))),
                      objectEachValueMatches(anyInteger(1)),
                    ),
                    { 'id-1': 1, 'id-2': 2 },
                  ),
                ],
                returnValue: exactlyLike({ count: 2 }),
                functionName: 'countKeys',
              }),
            },
            {
              trigger: async (setup: FunctionExecutorConfig) =>
                setup.getFunction(setup.mock.functionHandle)({
                  'id-1': 1,
                  'id-2': 2,
                }),
              testResponse: (returnValue: unknown) => {
                expect(returnValue).toEqual({ count: 2 });
              },
            },
          ));
      });
    },
  );
});
