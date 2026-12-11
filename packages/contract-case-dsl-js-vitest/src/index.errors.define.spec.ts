import { describe, it, expect, beforeAll, afterAll } from 'vitest';
import * as fs from 'node:fs';
import * as os from 'node:os';
import * as path from 'node:path';

// These imports are our code under test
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
  //
  // ERR-02 and ERR-04 are missing: the JS wrapper reports a failing
  // testResponse / testErrorResponse as a configuration error, not as
  // expectations not met. None of these errors carries a user-facing stack
  // trace yet, so the stack trace assertions are missing too.
  describe('with an http client contract', () => {
    let contract: ContractCaseDefiner;

    beforeAll(() => {
      contract = makeDefiner({
        consumerName: 'error reporting http client',
        providerName: 'error reporting http server',
      });
    });

    // ERR-01
    it('[ERR-01] fails with a configuration error when the trigger throws in a success interaction', async () => {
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
      ).rejects.toMatchObject({ name: 'ContractCaseConfigurationError' });
    });

    // ERR-03
    it('[ERR-03] fails with a configuration error when the trigger fails an assertion in a rejecting interaction', async () => {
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
      ).rejects.toMatchObject({ name: 'ContractCaseConfigurationError' });
    });

    // ERR-05
    it("[ERR-05] fails with a configuration error when the trigger throws vitest's assertion error in a success interaction", async () => {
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
      ).rejects.toMatchObject({ name: 'ContractCaseConfigurationError' });
    });

    // ERR-06
    it('[ERR-06] fails endRecord() with expectations not met', async () => {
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

    // ERR-07
    it('[ERR-07] fails with expectations not met when the registered function throws, but the contract says it returns', async () => {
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

    // ERR-08
    it('[ERR-08] fails with expectations not met when the registered function returns, but the contract says it throws', async () => {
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

    // ERR-09
    it('[ERR-09] fails endRecord() with expectations not met', async () => {
      await expect(contract.endRecord()).rejects.toMatchObject({
        name: 'ContractCaseExpectationsNotMet',
      });
    });

    // ERR-10
    it('[ERR-10] fails with a configuration error for an interaction after endRecord()', async () => {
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

  describe('[ERR-11] a state with no state handler, in a provider-driven definition', () => {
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

  describe('[ERR-12] willSendHttpRequest with no trigger', () => {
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

  // ERR-13 is missing: the JS wrapper throws an INVALID_CONFIG error
  // synchronously (instead of MISSING_TEST_FUNCTION) when a trigger is given
  // without a testResponse.

  describe("[ERR-14] willReceiveFunctionCall for a handle that isn't registered", () => {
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
