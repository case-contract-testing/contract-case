import { describe, it, expect } from 'vitest';
import {
  willCallFunction,
  willCallThrowingFunction,
  FunctionExecutorConfig,
  FunctionCompletedExceptionally,
  defineContract,
  shapedLike,
  anyInteger,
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
        it('[FC-01] returns null', () =>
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
        it('[FC-02] returns the concatenation of its arguments', () =>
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
        it('[FC-03] matcher in an argument', () =>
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
      describe('function with a complex return value', () => {
        const returnValue = { a: { b: anyInteger(2) }, c: 'd' };

        it('[FC-05] complex return value, stripMatchers', () =>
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
        it('[FC-06] states on a function interaction', () =>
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
        it('[FC-07] function that throws', () =>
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
        it('[FC-08] throws with the example error internals', () =>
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
    },
  );
});
