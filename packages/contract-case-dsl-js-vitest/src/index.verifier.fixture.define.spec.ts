import { beforeAll, describe, expect, it } from 'vitest';
import {
  defineContract,
  FunctionExecutorConfig,
  inState,
  willCallFunction,
  willReceiveFunctionCall,
} from './index.js';

// Writes the small contracts that the verifier, logging and broker tests read.
//
// They have their own directory, so that the main function contracts can change
// without breaking those tests.
//
// If you change an interaction here, run this test once with the environment
// variable CASE_changedContracts=OVERWRITE, and commit the result.
const FIXTURE_CONFIG = {
  contractDir: 'verifier-fixture-contracts',
  // Only write the main contracts, so that each contract is in the directory once
  contractsToWrite: ['main' as const],
  publish: false as const,
};

describe('verifier fixture contracts', () => {
  describe('function caller', () => {
    defineContract(
      {
        ...FIXTURE_CONFIG,
        consumerName: 'function caller',
        providerName: 'function execution',
      },
      (contract) => {
        it('[FN-CD-01] function with no arguments (verifier fixture)', () =>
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

        it('[FN-CD-02] function with literal arguments (verifier fixture)', () =>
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
              testResponse: (returnValue) => {
                expect(returnValue).toEqual('example2');
              },
            },
          ));

        it('[FN-CD-06] function with states (verifier fixture)', () =>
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
              testResponse: (returnValue) => {
                expect(returnValue).toEqual('bar');
              },
            },
          ));
      },
    );
  });

  // Has the same provider as the contract above, so that filtering by consumer
  // name can be tested
  describe('other function caller', () => {
    defineContract(
      {
        ...FIXTURE_CONFIG,
        consumerName: 'other function caller',
        providerName: 'function execution',
      },
      (contract) => {
        it('[FN-CD-01] function with no arguments (verifier fixture, other consumer)', () =>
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
      },
    );
  });

  describe('function implementer', () => {
    defineContract(
      {
        ...FIXTURE_CONFIG,
        consumerName: 'function execution',
        providerName: 'function definer',
      },
      (contract) => {
        const NO_ARG_FUNCTION_HANDLE = 'NO ARG FUNCTION';
        beforeAll(() => {
          contract.registerFunction(NO_ARG_FUNCTION_HANDLE, () => {});
        });

        it('[FN-ID-01] function with no arguments (verifier fixture)', () =>
          contract.runInteraction({
            definition: willReceiveFunctionCall({
              arguments: [],
              returnValue: null,
              functionName: NO_ARG_FUNCTION_HANDLE,
            }),
          }));
      },
    );
  });
});
