import { describe, it, expect, beforeEach } from 'vitest';

import { verifyContract } from './boundaries/vitest/vitest.js';
import { makeFunctionCallerFunctions } from './__tests__/fixtures/functionCallerFunctions.js';
import { runVerification } from './__tests__/fixtures/runVerification.js';
import { makeStateRecorder } from './__tests__/fixtures/stateRecorder.js';
import {
  fcStateHandlers,
  fcVerifierConfig,
  registerFcFunctions,
} from './__tests__/fixtures/verifierFixtureContracts.js';
import { ContractVerifier } from './index.js';

// verifyContract makes a test for each interaction in the contract
describe('[FN-IV-01] registerFunction on the verifier', () => {
  const { stateHandlers, registerAll } = makeFunctionCallerFunctions();

  verifyContract(
    {
      providerName: 'function execution',
      throwOnFail: true,
      stateHandlers,
    },
    registerAll,
  );
});

describe('function not registered at verification', () => {
  let verifier: ContractVerifier;
  beforeEach(() => {
    verifier = new ContractVerifier({
      ...fcVerifierConfig,
      stateHandlers: fcStateHandlers(),
      throwOnFail: true,
    });
    registerFcFunctions(verifier, { skip: ['concatenate'] });
  });

  it('[FN-IV-02] fails with a ContractCaseConfigurationError', async () => {
    await expect(runVerification(verifier)).rejects.toMatchObject({
      name: 'ContractCaseConfigurationError',
      contractCaseErrorCode: 'MISSING_REGISTERED_FUNCTION',
    });
  });
});

describe('state handlers around a registered function', () => {
  it('[FN-IV-03] calls every setup, then the function, then every teardown', async () => {
    const recorder = makeStateRecorder();
    let store: Map<string, string> | undefined;

    const verifier = new ContractVerifier({
      consumerName: 'function caller',
      providerName: 'function execution',
      // This contract has only the FN-CD-06 interaction. It's written by
      // index.fix.define.spec.ts
      contractDir: './single-case-contracts/FN-IV-03',
      publish: 'NEVER',
      printResults: false,
      throwOnFail: true,
      stateHandlers: {
        ...recorder.setupAndTeardown('The map is not null', {
          onSetup: () => {
            store = new Map();
          },
        }),
        ...recorder.setupAndTeardown("The key 'foo' is set to 'bar'", {
          onSetup: () => {
            store?.set('foo', 'bar');
          },
        }),
      },
    });
    verifier.registerFunction('keyValueStore', (key: string) => {
      recorder.recordInteraction();
      return store?.get(key);
    });

    await expect(runVerification(verifier)).resolves.toMatchObject([
      { compatibility: 'COMPATIBLE' },
    ]);

    expect(recorder.calls.slice(0, 3)).toEqual([
      'setup:The map is not null',
      "setup:The key 'foo' is set to 'bar'",
      'interaction',
    ]);
    // The spec doesn't give an order for the teardowns
    expect(recorder.calls.slice(3).sort()).toEqual([
      "teardown:The key 'foo' is set to 'bar'",
      'teardown:The map is not null',
    ]);
  });
});
