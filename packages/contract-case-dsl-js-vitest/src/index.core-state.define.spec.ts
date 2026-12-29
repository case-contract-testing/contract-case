import { describe, it, expect, beforeEach, afterEach } from 'vitest';

import * as fs from 'node:fs';
import * as os from 'node:os';
import * as path from 'node:path';
import { setTimeout as delay } from 'node:timers/promises';

import { makeStateRecorder } from './__tests__/fixtures/stateRecorder.js';
import type { StateRecorder } from './__tests__/fixtures/stateRecorder.js';
import {
  ContractCaseDefiner,
  defineContract,
  inState,
  stateVariable,
  willCallFunction,
  willReceiveFunctionCall,
} from './index.js';
import type { FunctionExecutorConfig, StateHandlers } from './index.js';

const testRunId =
  process.env['VITEST_POOL_ID'] || 'VITEST_POOL_ID_WAS_UNDEFINED';

const STATE = 'The value is 1';
const FUNCTION_NAME = 'NO ARG FUNCTION';

const AROUND_THE_INTERACTION = [
  `setup:${STATE}`,
  'interaction',
  `teardown:${STATE}`,
];

// The provider side is under test in these, so that the handlers are called
const implementerStandIn = willReceiveFunctionCall({
  arguments: [],
  returnValue: null,
  functionName: FUNCTION_NAME,
});

describe('state handlers during definition', () => {
  let contractDir: string;
  let recorder: StateRecorder;

  beforeEach(() => {
    contractDir = fs.mkdtempSync(path.join(os.tmpdir(), 'case-states-'));
    recorder = makeStateRecorder();
  });

  afterEach(() => {
    fs.rmSync(contractDir, { recursive: true, force: true });
  });

  const makeDefiner = (stateHandlers?: StateHandlers) => {
    const contract = new ContractCaseDefiner({
      consumerName: 'state handler caller',
      providerName: 'state handler implementer',
      testRunId,
      contractDir,
      changedContracts: 'OVERWRITE',
      publish: 'NEVER',
      printResults: false,
      logLevel: 'none',
      ...(stateHandlers ? { stateHandlers } : {}),
    });
    contract.registerFunction(FUNCTION_NAME, () => {
      recorder.recordInteraction();
    });
    return contract;
  };

  describe('what a handler looks like', () => {
    it('[CORE-STATE-01] calls a handler that is only a setup function', async () => {
      await makeDefiner(recorder.setupOnly(STATE)).runInteraction({
        states: [inState(STATE)],
        definition: implementerStandIn,
      });
      expect(recorder.calls).toEqual([`setup:${STATE}`, 'interaction']);
    });

    describe('when setup returns variables', () => {
      const VARIABLE_STATE = 'A value exists';
      const ECHO_FUNCTION = 'echo';

      /** Runs the interaction, and returns the values that the function saw */
      const runWithVariable = async (stateHandlers: StateHandlers) => {
        const seenValues: unknown[] = [];
        const contract = makeDefiner(stateHandlers);
        contract.registerFunction(ECHO_FUNCTION, (value: unknown) => {
          recorder.recordInteraction();
          seenValues.push(value);
          return value;
        });
        await contract.runInteraction({
          states: [inState(VARIABLE_STATE, { value: 'default' })],
          definition: willReceiveFunctionCall({
            arguments: [stateVariable('value')],
            returnValue: stateVariable('value'),
            functionName: ECHO_FUNCTION,
          }),
        });
        return seenValues;
      };

      const onSetup = () => ({ value: 'from-handler' });

      it('[CORE-STATE-02] gives the interaction the variables from a setup function', async () => {
        const seenValues = await runWithVariable(
          recorder.setupOnly(VARIABLE_STATE, { onSetup }),
        );
        expect(recorder.calls).toEqual([
          `setup:${VARIABLE_STATE}`,
          'interaction',
        ]);
        expect(seenValues).toEqual(['from-handler']);
      });

      it('[CORE-STATE-04] gives the interaction the variables from a setup with a teardown', async () => {
        const seenValues = await runWithVariable(
          recorder.setupAndTeardown(VARIABLE_STATE, { onSetup }),
        );
        expect(recorder.calls).toEqual([
          `setup:${VARIABLE_STATE}`,
          'interaction',
          `teardown:${VARIABLE_STATE}`,
        ]);
        expect(seenValues).toEqual(['from-handler']);
      });
    });

    it('[CORE-STATE-03] calls setup before the interaction, and teardown after it', async () => {
      await makeDefiner(recorder.setupAndTeardown(STATE)).runInteraction({
        states: [inState(STATE)],
        definition: implementerStandIn,
      });
      expect(recorder.calls).toEqual(AROUND_THE_INTERACTION);
    });

    it('[CORE-STATE-05] accepts synchronous handlers', async () => {
      const setup = (): void => {
        recorder.calls.push(`setup:${STATE}`);
      };
      const teardown = (): void => {
        recorder.calls.push(`teardown:${STATE}`);
      };
      await makeDefiner({ [STATE]: { setup, teardown } }).runInteraction({
        states: [inState(STATE)],
        definition: implementerStandIn,
      });
      expect(recorder.calls).toEqual(AROUND_THE_INTERACTION);
    });

    it('[CORE-STATE-05] waits for asynchronous handlers to finish', async () => {
      // These record when they end, not when they start. So if anything didn't
      // wait for them, the recorded order would be wrong
      const setup = async (): Promise<void> => {
        await delay(50);
        recorder.calls.push(`setup:${STATE}`);
      };
      const teardown = async (): Promise<void> => {
        await delay(50);
        recorder.calls.push(`teardown:${STATE}`);
      };
      await makeDefiner({ [STATE]: { setup, teardown } }).runInteraction({
        states: [inState(STATE)],
        definition: implementerStandIn,
      });
      expect(recorder.calls).toEqual(AROUND_THE_INTERACTION);
    });
  });

  describe('where a handler can be set', () => {
    it("[CORE-STATE-06] calls a handler in the definer's config", async () => {
      const contract = makeDefiner(recorder.setupAndTeardown(STATE));
      // No config for the interaction, so that the handler can only come from
      // the definer
      await contract.runInteraction({
        states: [inState(STATE)],
        definition: implementerStandIn,
      });
      expect(recorder.calls).toEqual(AROUND_THE_INTERACTION);
    });

    it("[CORE-STATE-07] calls a handler in one interaction's config", async () => {
      const contract = makeDefiner();
      await contract.runInteraction(
        { states: [inState(STATE)], definition: implementerStandIn },
        { stateHandlers: recorder.setupAndTeardown(STATE) },
      );
      expect(recorder.calls).toEqual(AROUND_THE_INTERACTION);
    });

    it("[CORE-STATE-10] prefers the interaction's handler to the definer's", async () => {
      const contract = makeDefiner(
        recorder.setupAndTeardown(STATE, { label: 'outer' }),
      );
      await contract.runInteraction(
        { states: [inState(STATE)], definition: implementerStandIn },
        {
          stateHandlers: recorder.setupAndTeardown(STATE, { label: 'inner' }),
        },
      );
      expect(recorder.calls).toEqual([
        `inner:setup:${STATE}`,
        'interaction',
        `inner:teardown:${STATE}`,
      ]);
    });
  });

  it('[CORE-STATE-11] calls every setup in order, and every teardown after the interaction', async () => {
    const stateNames = ['First', 'Second', 'Third'];
    // The handlers are configured in a different order to the interaction's
    // states, because the interaction's order is the one that matters
    const stateHandlers = {
      ...recorder.setupAndTeardown('Third'),
      ...recorder.setupAndTeardown('First'),
      ...recorder.setupAndTeardown('Second'),
    };
    await makeDefiner(stateHandlers).runInteraction({
      states: stateNames.map((name) => inState(name)),
      definition: implementerStandIn,
    });

    expect(recorder.calls.slice(0, 4)).toEqual([
      'setup:First',
      'setup:Second',
      'setup:Third',
      'interaction',
    ]);
    // The spec doesn't give an order for the teardowns
    expect(recorder.calls.slice(4).sort()).toEqual([
      'teardown:First',
      'teardown:Second',
      'teardown:Third',
    ]);
  });

  it('[CORE-STATE-17] fails without running the interaction when a setup throws', async () => {
    const contract = makeDefiner(
      recorder.setupAndTeardown(STATE, {
        onSetup: () => {
          throw new Error('setup broke');
        },
      }),
    );
    const error = await contract
      .runInteraction({
        states: [inState(STATE)],
        definition: implementerStandIn,
      })
      .then(
        () => undefined,
        (e: unknown) => e,
      );
    expect(error).toMatchObject({
      name: 'ContractCaseConfigurationError',
      contractCaseErrorCode: 'UNDOCUMENTED',
    });
    expect((error as Error).message).toContain(STATE);
    expect((error as Error).message).toContain('setup broke');
    expect(recorder.calls).not.toContain('interaction');
  });

  it('[CORE-STATE-15] fails with a MISSING_STATE_HANDLER configuration error when a state has no handler', async () => {
    await expect(
      makeDefiner().runInteraction({
        states: [inState(STATE)],
        definition: implementerStandIn,
      }),
    ).rejects.toMatchObject({
      name: 'ContractCaseConfigurationError',
      contractCaseErrorCode: 'MISSING_STATE_HANDLER',
    });
  });
});

// This makes sure that state handlers don't interfere with each other, by
// setting the same kind of state repeatedly, with different values
const VALUES = Array.from({ length: 23 }, (_, n) => n);

describe('repeated states', () => {
  defineContract(
    {
      consumerName: 'repeated state caller',
      providerName: 'repeated state implementer',
      // This contract isn't published to the broker, so the verification
      // uses the contract written locally
      publish: false,
    },
    (contract) => {
      describe('many states do not interfere', () => {
        VALUES.forEach((n) => {
          it(`[CORE-STATE-12] returns ${n} when the value is ${n}`, () =>
            contract.runInteraction(
              {
                states: [inState(`The value is ${n}`)],
                definition: willCallFunction({
                  arguments: [],
                  returnValue: n,
                  functionName: 'getValue',
                }),
              },
              {
                trigger: async (setup: FunctionExecutorConfig) =>
                  setup.getFunction(setup.mock.functionHandle)(),
                testResponse: (returnValue) => {
                  expect(returnValue).toEqual(n);
                },
              },
            ));
        });
      });
    },
  );
});
