import { describe, it, expect, beforeAll, afterAll, beforeEach } from 'vitest';

import * as fs from 'node:fs';
import * as os from 'node:os';
import * as path from 'node:path';

import { runVerification } from './__tests__/fixtures/runVerification.js';
import {
  fcVerifierConfig,
  registerFcFunctions,
} from './__tests__/fixtures/verifierFixtureContracts.js';
import { verifyContract } from './boundaries/vitest/vitest.js';
import { makeStateRecorder } from './__tests__/fixtures/stateRecorder.js';
import type { StateRecorder } from './__tests__/fixtures/stateRecorder.js';
import {
  ContractCaseDefiner,
  ContractVerifier,
  inState,
  willCallFunction,
} from './index.js';
import type { FunctionExecutorConfig, StateHandlers } from './index.js';

const testRunId =
  process.env['VITEST_POOL_ID'] || 'VITEST_POOL_ID_WAS_UNDEFINED';

const STATE = 'The value is 1';
const contractDetails = {
  consumerName: 'state handler caller',
  providerName: 'state handler implementer',
};

const AROUND_THE_INTERACTION = [
  `setup:${STATE}`,
  'interaction',
  `teardown:${STATE}`,
];

describe('state handlers during verification', () => {
  let contractDir: string;
  let recorder: StateRecorder;

  // Verification only calls state handlers when the provider is under test. So
  // this contract is written from the caller's side, for the implementer to
  // verify.
  beforeAll(async () => {
    contractDir = fs.mkdtempSync(path.join(os.tmpdir(), 'case-states-'));
    const contract = new ContractCaseDefiner({
      ...contractDetails,
      testRunId,
      contractDir,
      contractsToWrite: ['main'],
      changedContracts: 'OVERWRITE',
      publish: 'NEVER',
      printResults: false,
    });
    await contract.runInteraction(
      {
        states: [inState(STATE)],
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
          expect(returnValue).toBeNull();
        },
      },
    );
    await contract.endRecord();
  });

  afterAll(() => {
    fs.rmSync(contractDir, { recursive: true, force: true });
  });

  beforeEach(() => {
    recorder = makeStateRecorder();
  });

  const verify = async ({
    constructorHandlers,
    runHandlers,
  }: {
    constructorHandlers?: StateHandlers;
    runHandlers?: StateHandlers;
  }) => {
    const verifier = new ContractVerifier({
      ...contractDetails,
      contractDir,
      publish: 'NEVER',
      printResults: false,
      throwOnFail: true,
      ...(constructorHandlers ? { stateHandlers: constructorHandlers } : {}),
    });
    verifier.registerFunction('zeroArgs', () => {
      recorder.recordInteraction();
      return null;
    });
    const contracts = verifier.prepareVerificationTests(
      runHandlers ? { stateHandlers: runHandlers } : {},
    );
    expect(contracts.flatMap(({ testHandles }) => testHandles)).toHaveLength(1);
    const [contract] = contracts;
    await verifier.runPreparedTest(contract!.testHandles[0]!);
    await verifier.closePreparedVerification(contract!.contractIndex);
  };

  it("[CORE-STATE-08] calls a handler in the verifier's constructor config", async () => {
    await verify({ constructorHandlers: recorder.setupAndTeardown(STATE) });
    expect(recorder.calls).toEqual(AROUND_THE_INTERACTION);
  });

  it('[CORE-STATE-09] calls a handler given to one verification run', async () => {
    await verify({ runHandlers: recorder.setupAndTeardown(STATE) });
    expect(recorder.calls).toEqual(AROUND_THE_INTERACTION);
  });

  it("[CORE-STATE-10] prefers the run's handler to the constructor's", async () => {
    await verify({
      constructorHandlers: recorder.setupAndTeardown(STATE, { label: 'outer' }),
      runHandlers: recorder.setupAndTeardown(STATE, { label: 'inner' }),
    });
    expect(recorder.calls).toEqual([
      `inner:setup:${STATE}`,
      'interaction',
      `inner:teardown:${STATE}`,
    ]);
  });
});

describe('missing state handlers', () => {
  let verifier: ContractVerifier;
  beforeEach(() => {
    verifier = new ContractVerifier({ ...fcVerifierConfig, throwOnFail: true });
    registerFcFunctions(verifier);
  });

  it('[CORE-STATE-16] fails with a ContractCaseConfigurationError', async () => {
    await expect(runVerification(verifier)).rejects.toMatchObject({
      name: 'ContractCaseConfigurationError',
      contractCaseErrorCode: 'MISSING_STATE_HANDLER',
    });
  });
});

const VALUES = Array.from({ length: 23 }, (_, n) => n);

const verifierConfig = {
  providerName: 'repeated state implementer',
  // The repeated state contract isn't published to the broker, so it isn't
  // in the downloaded temp-contracts dir. Verify against the contract
  // written locally by the define spec.
  contractDir: './case-contracts',
  publish: false,
  throwOnFail: true,
} as const;

/**
 * Makes the 23 `The value is <n>` state handlers, which set the value
 * that `getValue` returns
 */
const makeSystemUnderTest = () => {
  let value = -1;
  const stateHandlers: StateHandlers = Object.fromEntries(
    VALUES.map((n) => [
      `The value is ${n}`,
      () => {
        value = n;
      },
    ]),
  );
  return { stateHandlers, getValue: () => value };
};

describe('[CORE-STATE-13] verifying many states', () => {
  const { stateHandlers, getValue } = makeSystemUnderTest();
  // The verifyContract harness prepares the verification, runs each prepared
  // test as its own test, and then closes the verification
  verifyContract({ ...verifierConfig, stateHandlers }, (verifier) => {
    verifier.registerFunction('getValue', getValue);
  });
});

describe('verifying many states, via prepared verification', () => {
  it('[CORE-STATE-14] passes', async () => {
    const { stateHandlers, getValue } = makeSystemUnderTest();
    const verifier = new ContractVerifier({ ...verifierConfig, stateHandlers });
    verifier.registerFunction('getValue', getValue);

    const contracts = verifier.prepareVerificationTests();
    expect(contracts.length).toBeGreaterThan(0);

    // The prepared tests must run in order, one at a time
    await contracts.reduce(
      (previousContract, contract) =>
        previousContract
          .then(() =>
            contract.testHandles.reduce(
              (previousTest, test) =>
                previousTest.then(() => verifier.runPreparedTest(test)),
              Promise.resolve(),
            ),
          )
          .then(async () => {
            await verifier.closePreparedVerification(contract.contractIndex);
          }),
      Promise.resolve(),
    );
  });
});
