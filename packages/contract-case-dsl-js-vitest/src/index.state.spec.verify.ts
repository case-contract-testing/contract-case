import { describe, it, expect, beforeAll, afterAll, beforeEach } from 'vitest';

import * as fs from 'node:fs';
import * as os from 'node:os';
import * as path from 'node:path';

import { runVerification } from './__tests__/fixtures/runVerification.js';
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

describe('state handlers around a registered function', () => {
  it('[FN-IV-03] calls every setup, then the function, then every teardown', async () => {
    const recorder = makeStateRecorder();
    let store: Map<string, string> | undefined;

    const verifier = new ContractVerifier({
      consumerName: 'function caller',
      providerName: 'function execution',
      // This contract has only the FN-CD-06 interaction. It's written by
      // index.verifier.fixture.define.spec.ts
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
