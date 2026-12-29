import api from './__tests__/client/http.js';
import {
  ContractCaseDefiner,
  defineContract,
  FunctionExecutorConfig,
  HttpRequestConfig,
  inState,
  willCallFunction,
  willReceiveFunctionCall,
  willSendHttpRequest,
} from './index.js';

// Writes the small contracts that the verifier, logging and broker tests read.
//
// They have their own directory, so that the main function contracts can change
// without breaking those tests.
//
// If you change an interaction here, run this test once with the environment
// variable CASE_changedContracts=OVERWRITE, and commit the result.
const WRITE_FIXTURE = {
  // Only write the main contracts, so that each contract is in the directory once
  contractsToWrite: ['main' as const],
  publish: false as const,
};

const FIXTURE_CONFIG = {
  ...WRITE_FIXTURE,
  contractDir: 'verifier-fixture-contracts',
};

// Each directory in here has one contract, for the spec case that the directory
// is named after. That case verifies the whole contract.
const SINGLE_CASE_CONTRACTS_DIR = 'single-case-contracts';

/** The FN-CD-06 interaction */
const runKeyValueStoreInteraction = (contract: ContractCaseDefiner) =>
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
  );

describe('verifier fixture contracts', () => {
  describe('function caller', () => {
    defineContract(
      {
        ...FIXTURE_CONFIG,
        consumerName: 'function caller',
        providerName: 'function execution',
      },
      (contract) => {
        it('[FIX-01] function with no arguments', () =>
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

        it('[FIX-01] function with literal arguments', () =>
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

        // eslint-disable-next-line jest/expect-expect -- the expect is in the function
        it('[FIX-01] function with states', () =>
          runKeyValueStoreInteraction(contract));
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
        it('[FIX-02] function with no arguments, from another consumer', () =>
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

        // eslint-disable-next-line jest/expect-expect
        it('[FIX-03] function with no arguments, as the implementer', () =>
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

  describe('for FN-IV-03', () => {
    defineContract(
      {
        ...WRITE_FIXTURE,
        contractDir: `${SINGLE_CASE_CONTRACTS_DIR}/FN-IV-03`,
        consumerName: 'function caller',
        providerName: 'function execution',
      },
      (contract) => {
        // eslint-disable-next-line jest/expect-expect -- the expect is in the function
        it('[FIX-04] function with states, alone in its contract', () =>
          runKeyValueStoreInteraction(contract));
      },
    );
  });

  describe('for HTTP-SV-02', () => {
    defineContract(
      {
        ...WRITE_FIXTURE,
        contractDir: `${SINGLE_CASE_CONTRACTS_DIR}/HTTP-SV-02`,
        consumerName: 'http response consumer',
        providerName: 'http response provider',
      },
      (contract) => {
        it('[FIX-05] request with two states, alone in its contract', () =>
          contract.runInteraction(
            {
              states: [
                inState('Server is up'),
                inState('With an active etag of abc123'),
              ],
              definition: willSendHttpRequest({
                request: {
                  method: 'GET',
                  path: '/health',
                  headers: {
                    accept: 'application/json',
                    'if-none-match': '"abc123"',
                  },
                },
                response: { status: 304 },
              }),
            },
            {
              trigger: (config: HttpRequestConfig) =>
                api(config.mock.baseUrl).healthIfNoneMatch('"abc123"'),
              testResponse: (health) => {
                expect(health).toEqual('not-modified');
              },
            },
          ));
      },
    );
  });
});
