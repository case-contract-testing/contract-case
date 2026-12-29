import { describe, expect } from 'vitest';

import { verifyContract } from './boundaries/vitest/vitest.js';
import {
  TriggerGroupMap,
  FunctionExecutorConfig,
  FunctionCompletedExceptionally,
} from './index.js';

// [FN-ID-08] The arities that the implementer contract covers
const arityArguments = [[], ['a'], ['a', 'b'], ['a', 'b', 'c']];

const describeArgs = (args: string[]) =>
  args.length === 0 ? '()' : `( ${args.map((a) => `"${a}"`).join(', ')} )`;

// A trigger group for every FN-ID interaction
const triggers = arityArguments.reduce(
  (groups, args) =>
    groups.addTriggerGroup(
      `An invocation of ARITY ${args.length} FUNCTION${describeArgs(args)}`,
      {
        trigger: async (setup: FunctionExecutorConfig) =>
          setup.getFunction(setup.mock.functionHandle)(...args),
        testResponses: {
          [`returns "${args.join(',')}"`]: (returnValue) =>
            expect(returnValue).toEqual(args.join(',')),
          [`returning "${args.join(',')}"`]: (returnValue) =>
            expect(returnValue).toEqual(args.join(',')),
        },
      },
    ),
  new TriggerGroupMap()
    .addTriggerGroup('An invocation of NO ARG FUNCTION()', {
      trigger: async (setup: FunctionExecutorConfig) =>
        setup.getFunction(setup.mock.functionHandle)(),
      testResponses: {
        'returns null': (returnValue) => expect(returnValue).toBe(null),
        'returning null': (returnValue) => expect(returnValue).toBe(null),
      },
    })
    .addTriggerGroup('An invocation of HAS ARGS FUNCTION( "example", 2 )', {
      trigger: async (setup: FunctionExecutorConfig) =>
        setup.getFunction(setup.mock.functionHandle)('example', 2),
      testResponses: {
        'returning "example2"': (returnValue) =>
          expect(returnValue).toEqual('example2'),
        'returns "example2"': (returnValue) =>
          expect(returnValue).toEqual('example2'),
      },
    })
    .addTriggerGroup('page message', {
      trigger: async (setup: FunctionExecutorConfig) =>
        setup.getFunction(setup.mock.functionHandle)(2),
      testResponses: {
        'returning "2 pages"': (returnValue) =>
          expect(returnValue).toEqual('2 pages'),
        'returns "2 pages"': (returnValue) =>
          expect(returnValue).toEqual('2 pages'),
      },
    })
    .addTriggerGroup('An invocation of THROWING FUNCTION()', {
      trigger: async (setup: FunctionExecutorConfig) =>
        setup.getFunction(setup.mock.functionHandle)(),
      testErrorResponses: {
        'throwing a CustomError': (e) => {
          expect(e).toBeInstanceOf(FunctionCompletedExceptionally);
          expect((e as FunctionCompletedExceptionally).errorClassName).toBe(
            'CustomError',
          );
        },
      },
    })
    .addTriggerGroup(
      'An invocation of THROWING FUNCTION WITH ERROR INTERNALS()',
      {
        trigger: async (setup: FunctionExecutorConfig) =>
          setup.getFunction(setup.mock.functionHandle)(),
        testErrorResponses: {
          'throwing an ErrorWithInternals with error internals': (e) => {
            expect(e).toBeInstanceOf(FunctionCompletedExceptionally);
            const thrown = e as FunctionCompletedExceptionally;
            expect(thrown.errorClassName).toBe('ErrorWithInternals');
            expect(thrown.errorInternals).toEqual({
              code: expect.any(Number),
              detail: expect.any(String),
            });
          },
        },
      },
    )
    .addTriggerGroup('named args with name and count', {
      trigger: async (setup: FunctionExecutorConfig) =>
        setup.getFunction(setup.mock.functionHandle)({
          name: 'example',
          count: 2,
        }),
      testResponses: {
        'returning "example2"': (returnValue) =>
          expect(returnValue).toEqual('example2'),
        'returns "example2"': (returnValue) =>
          expect(returnValue).toEqual('example2'),
      },
    })
    .addTriggerGroup('named args with name', {
      trigger: async (setup: FunctionExecutorConfig) =>
        setup.getFunction(setup.mock.functionHandle)({ name: 'example' }),
      testErrorResponses: {
        'throwing a CustomError with message: a string containing "went wrong"':
          (e) => {
            expect(e).toBeInstanceOf(FunctionCompletedExceptionally);
            expect((e as FunctionCompletedExceptionally).errorClassName).toBe(
              'CustomError',
            );
          },
      },
    }),
);

describe('[FN-CV-01] trigger groups for function contracts', () => {
  verifyContract({
    throwOnFail: true,
    providerName: 'function definer',
    triggers,
  });
});
