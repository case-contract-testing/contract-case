import { describe, it, expect, beforeAll, afterAll } from 'vitest';
import * as fs from 'node:fs';
import * as os from 'node:os';
import * as path from 'node:path';

// These imports are our code under test
import api from './__tests__/client/http.js';
import { ApiError } from './__tests__/client/entities/apiErrors.js';

// These imports are from Case
import {
  ContractCaseDefiner,
  inState,
  willReceiveFunctionCall,
  willReceiveFunctionCallAndThrow,
  willReceiveHttpRequest,
  willSendHttpRequest,
  HttpRequestConfig,
} from './index.js';
import type { ContractCaseConfig } from './index.js';

const testRunId =
  process.env['VITEST_POOL_ID'] || 'VITEST_POOL_ID_WAS_UNDEFINED';

const getHealth = (config: HttpRequestConfig) =>
  api(config.mock.baseUrl).health();

// User-facing stack traces must lead to the user's test file, which is this one
const NAMES_THIS_FILE = expect.stringContaining('index.errors.define.spec');

const getHealthIsUp = willSendHttpRequest({
  request: { method: 'GET', path: '/health' },
  response: { status: 200, body: { status: 'up' } },
});

const getHealthIsDown = willSendHttpRequest({
  request: { method: 'GET', path: '/health' },
  response: { status: 503 },
});

describe('errors and how they are reported', () => {
  let contractDir: string;

  beforeAll(() => {
    // Nothing in this file should successfully write a contract, but if it
    // does, it shouldn't overwrite any committed contracts
    contractDir = fs.mkdtempSync(path.join(os.tmpdir(), 'case-errors-'));
  });

  afterAll(() => {
    fs.rmSync(contractDir, { recursive: true, force: true });
  });

  const makeDefiner = (config: ContractCaseConfig) =>
    new ContractCaseDefiner({
      testRunId,
      publish: 'NEVER',
      contractDir,
      printResults: false,
      logLevel: 'none',
      ...config,
    });

  // These cases are all in one describe, with one definer, so that we can
  // assert that endRecord() fails after the failing interactions.
  describe('with an http client contract', () => {
    let contract: ContractCaseDefiner;

    beforeAll(() => {
      contract = makeDefiner({
        consumerName: 'error reporting http client',
        providerName: 'error reporting http server',
      });
    });

    // CORE-RPT-06
    it('[CORE-RPT-06] fails with a configuration error when the trigger throws in a success interaction', async () => {
      await expect(
        contract.runInteraction(
          { states: [inState('Server is up')], definition: getHealthIsUp },
          {
            trigger: async () => {
              throw new Error('This is meant to fail');
            },
            testResponse: (health) => {
              expect(health).toEqual('up');
            },
          },
        ),
      ).rejects.toMatchObject({
        name: 'ContractCaseConfigurationError',
        userFacingStackTrace: NAMES_THIS_FILE,
        // The deprecated spelling
        userFacingStacktrace: NAMES_THIS_FILE,
      });
    });

    // CORE-RPT-07
    it("[CORE-RPT-07] fails with expectations not met when the trigger throws an error that testErrorResponse doesn't expect", async () => {
      await expect(
        contract.runRejectingInteraction(
          { states: [inState('Server is down')], definition: getHealthIsDown },
          {
            trigger: async () => {
              throw new Error('This is meant to fail');
            },
            testErrorResponse: (e) => {
              expect(e).toBeInstanceOf(ApiError);
            },
          },
        ),
      ).rejects.toMatchObject({
        name: 'ContractCaseExpectationsNotMet',
        userFacingStackTrace: NAMES_THIS_FILE,
      });
    });

    // CORE-RPT-08
    it('[CORE-RPT-08] fails with a configuration error when the trigger fails an assertion in a rejecting interaction', async () => {
      await expect(
        contract.runRejectingInteraction(
          { states: [inState('Server is down')], definition: getHealthIsDown },
          {
            trigger: async (config: HttpRequestConfig) => {
              // This assertion is expected to fail
              expect(config.mock.baseUrl).toEqual('This is meant to fail');
              throw new Error("This shouldn't be reachable");
            },
            testErrorResponse: (e) => {
              expect(e).toBeInstanceOf(ApiError);
            },
          },
        ),
      ).rejects.toMatchObject({
        name: 'ContractCaseConfigurationError',
        userFacingStackTrace: NAMES_THIS_FILE,
      });
    });

    // CORE-RPT-09
    it('[CORE-RPT-09] fails with expectations not met when testResponse fails an assertion', async () => {
      await expect(
        contract.runInteraction(
          { states: [inState('Server is up')], definition: getHealthIsUp },
          {
            trigger: getHealth,
            testResponse: (health) => {
              // This assertion is expected to fail
              expect(health).toEqual('This is meant to fail');
            },
          },
        ),
      ).rejects.toMatchObject({
        name: 'ContractCaseExpectationsNotMet',
        userFacingStackTrace: NAMES_THIS_FILE,
      });
    });

    // CORE-RPT-10
    it("[CORE-RPT-10] fails with a configuration error when the trigger throws vitest's assertion error in a success interaction", async () => {
      await expect(
        contract.runInteraction(
          { states: [inState('Server is up')], definition: getHealthIsUp },
          {
            trigger: async () => {
              // This assertion is expected to fail
              expect('a value').toEqual('This is meant to fail');
            },
            testResponse: (health) => {
              expect(health).toEqual('up');
            },
          },
        ),
      ).rejects.toMatchObject({
        name: 'ContractCaseConfigurationError',
        userFacingStackTrace: NAMES_THIS_FILE,
      });
    });

    // CORE-RPT-11
    it('[CORE-RPT-11] fails endRecord() with expectations not met', async () => {
      await expect(contract.endRecord()).rejects.toMatchObject({
        name: 'ContractCaseExpectationsNotMet',
      });
    });
  });

  // These cases are all in one describe, with one definer, so that we can
  // assert that endRecord() fails, and that nothing can run after it
  describe('with a function implementer contract', () => {
    let contract: ContractCaseDefiner;

    beforeAll(() => {
      contract = makeDefiner({
        consumerName: 'error reporting function caller',
        providerName: 'error reporting function implementer',
      });
      contract.registerFunction('NO ARG FUNCTION', () => null);
      contract.registerFunction('THROWING FUNCTION', () => {
        throw new Error('Oh no');
      });
    });

    // FN-ID-09
    it('[FN-ID-09] fails with expectations not met when the registered function throws, but the contract says it returns', async () => {
      await expect(
        contract.runInteraction({
          definition: willReceiveFunctionCall({
            arguments: [],
            returnValue: null,
            functionName: 'THROWING FUNCTION',
          }),
        }),
      ).rejects.toMatchObject({ name: 'ContractCaseExpectationsNotMet' });
    });

    // FN-ID-10
    it('[FN-ID-10] fails with expectations not met when the registered function returns, but the contract says it throws', async () => {
      await expect(
        contract.runInteraction({
          definition: willReceiveFunctionCallAndThrow({
            arguments: [],
            errorClassName: 'CustomError',
            functionName: 'NO ARG FUNCTION',
          }),
        }),
      ).rejects.toMatchObject({ name: 'ContractCaseExpectationsNotMet' });
    });

    // FN-ID-11
    it('[FN-ID-11] fails endRecord() with expectations not met', async () => {
      await expect(contract.endRecord()).rejects.toMatchObject({
        name: 'ContractCaseExpectationsNotMet',
      });
    });

    // CORE-CFG-03
    it('[CORE-CFG-03] fails with a configuration error for an interaction after endRecord()', async () => {
      await expect(
        contract.runInteraction({
          definition: willReceiveFunctionCall({
            arguments: [],
            returnValue: null,
            functionName: 'NO ARG FUNCTION',
          }),
        }),
      ).rejects.toMatchObject({ name: 'ContractCaseConfigurationError' });
    });
  });

  describe('[CORE-STATE-15] a state with no state handler, in a provider-driven definition', () => {
    it('fails with a MISSING_STATE_HANDLER configuration error', async () => {
      const contract = makeDefiner({
        consumerName: 'error reporting http client',
        providerName: 'error reporting http server',
        mockConfig: {
          http: {
            // Nothing listens here. The definition fails before any request
            // is sent
            baseUrlUnderTest: 'http://localhost:8110',
          },
        },
      });
      await expect(
        contract.runInteraction({
          states: [inState('Server is up')],
          definition: willReceiveHttpRequest({
            request: { method: 'GET', path: '/health' },
            response: { status: 200, body: { status: 'up' } },
          }),
        }),
      ).rejects.toMatchObject({
        name: 'ContractCaseConfigurationError',
        contractCaseErrorCode: 'MISSING_STATE_HANDLER',
      });
    });
  });

  describe('[CORE-RPT-12] willSendHttpRequest with no trigger', () => {
    it('fails with a MISSING_TRIGGER_FUNCTION configuration error', async () => {
      const contract = makeDefiner({
        consumerName: 'error reporting http client',
        providerName: 'error reporting http server',
      });
      await expect(
        contract.runInteraction({ definition: getHealthIsUp }),
      ).rejects.toMatchObject({
        name: 'ContractCaseConfigurationError',
        contractCaseErrorCode: 'MISSING_TRIGGER_FUNCTION',
      });
    });
  });

  describe('[CORE-RPT-13] a trigger with no test response', () => {
    let contract: ContractCaseDefiner;

    beforeAll(() => {
      contract = makeDefiner({
        consumerName: 'error reporting http client',
        providerName: 'error reporting http server',
      });
    });

    it('[CORE-RPT-13] fails with a MISSING_TEST_FUNCTION configuration error in a success interaction', async () => {
      await expect(
        contract.runInteraction(
          { definition: getHealthIsUp },
          { trigger: getHealth },
        ),
      ).rejects.toMatchObject({
        name: 'ContractCaseConfigurationError',
        contractCaseErrorCode: 'MISSING_TEST_FUNCTION',
      });
    });

    it('[CORE-RPT-13] fails with a MISSING_TEST_FUNCTION configuration error in a rejecting interaction', async () => {
      await expect(
        contract.runRejectingInteraction(
          { definition: getHealthIsDown },
          { trigger: getHealth },
        ),
      ).rejects.toMatchObject({
        name: 'ContractCaseConfigurationError',
        contractCaseErrorCode: 'MISSING_TEST_FUNCTION',
      });
    });
  });

  // This is specific to JS, where a trigger can throw before it returns a promise
  describe('a trigger that throws synchronously, in a rejecting interaction', () => {
    it('passes the error to testErrorResponse', async () => {
      const contract = makeDefiner({
        consumerName: 'error reporting http client',
        providerName: 'error reporting http server',
      });
      const syncError = new Error('Thrown synchronously');
      const receivedErrors: Error[] = [];

      // This still fails, because the mock server never got the request
      await expect(
        contract.runRejectingInteraction(
          { definition: getHealthIsDown },
          {
            trigger: () => {
              throw syncError;
            },
            testErrorResponse: (e) => {
              receivedErrors.push(e);
            },
          },
        ),
      ).rejects.toMatchObject({ name: 'ContractCaseConfigurationError' });
      expect(receivedErrors).toEqual([syncError]);
    });
  });

  describe("[FN-ID-12] willReceiveFunctionCall for a handle that isn't registered", () => {
    it('fails with a MISSING_REGISTERED_FUNCTION configuration error', async () => {
      const contract = makeDefiner({
        consumerName: 'error reporting function caller',
        providerName: 'error reporting function implementer',
      });
      await expect(
        contract.runInteraction({
          definition: willReceiveFunctionCall({
            arguments: [],
            returnValue: null,
            functionName: 'THIS FUNCTION IS NOT REGISTERED',
          }),
        }),
      ).rejects.toMatchObject({
        name: 'ContractCaseConfigurationError',
        contractCaseErrorCode: 'MISSING_REGISTERED_FUNCTION',
      });
    });
  });
});
