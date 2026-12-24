import * as fs from 'node:fs';
import * as os from 'node:os';
import * as path from 'node:path';

import { describe, it, expect, afterAll, beforeEach } from 'vitest';

import {
  ContractCaseDefiner,
  ContractVerifier,
  defineContract,
  willCallFunction,
} from './index.js';
import type {
  ContractCaseConfig,
  ContractCaseVerifierConfig,
  FunctionExecutorConfig,
  LogLevel,
  StateHandlers,
} from './index.js';
import {
  makeRecordingPrinter,
  RecordingPrinter,
} from './__tests__/fixtures/RecordingPrinter.js';

// These contracts are committed fixtures, so that these tests don't depend on
// the function caller suites. See script/generate-verifier-contracts.ts for
// how to regenerate them.
const VERIFIER_CONTRACTS = './src/__tests__/fixtures/verifier-contracts';

const baseConfig: ContractCaseVerifierConfig = {
  contractDir: VERIFIER_CONTRACTS,
  consumerName: 'function caller',
  providerName: 'function execution',
  publish: false,
};

const fcStateHandlers = (): StateHandlers => ({
  'The map is not null': () => {},
  "The key 'foo' is set to 'bar'": () => {},
});

const registerFcFunctions = (verifier: ContractVerifier) => {
  verifier.registerFunction('zeroArgs', () => null);
  verifier.registerFunction('concatenate', (a, b) => `${a}${b}`);
  verifier.registerFunction('keyValueStore', (key) =>
    key === 'foo' ? 'bar' : undefined,
  );
};

const registerWronglyBehavingFcFunctions = (verifier: ContractVerifier) => {
  verifier.registerFunction('zeroArgs', () => 'not null');
  verifier.registerFunction('concatenate', () => 'not the concatenation');
  verifier.registerFunction('keyValueStore', () => 'not bar');
};

/**
 * Runs every prepared test, and closes every contract, like the
 * verifyContract harness does.
 */
const runVerification = async (verifier: ContractVerifier) => {
  const contracts = verifier.prepareVerificationTests();
  // eslint-disable-next-line no-restricted-syntax
  for (const contract of contracts) {
    // eslint-disable-next-line no-restricted-syntax
    for (const test of contract.testHandles) {
      // eslint-disable-next-line no-await-in-loop
      await verifier.runPreparedTest(test);
    }
    // eslint-disable-next-line no-await-in-loop
    await verifier.closePreparedVerification(contract.contractIndex);
  }
};

/** A passing verification, like FN-IV-01 */
const runPassingVerification = (
  printer: RecordingPrinter,
  config: Partial<ContractCaseVerifierConfig>,
) => {
  const verifier = new ContractVerifier(
    {
      ...baseConfig,
      stateHandlers: fcStateHandlers(),
      throwOnFail: true,
      ...config,
    },
    printer,
  );
  registerFcFunctions(verifier);
  return runVerification(verifier);
};

/** A failing verification that doesn't throw, like CORE-CFG-08 */
const runFailingVerification = (
  printer: RecordingPrinter,
  config: Partial<ContractCaseVerifierConfig>,
) => {
  const verifier = new ContractVerifier(
    {
      ...baseConfig,
      stateHandlers: fcStateHandlers(),
      throwOnFail: false,
      ...config,
    },
    printer,
  );
  registerWronglyBehavingFcFunctions(verifier);
  return runVerification(verifier);
};

/** The caller stand-in: FN-CD-01, with the given testResponse */
const runCallerStandIn = (
  contract: ContractCaseDefiner,
  testResponse: (returnValue: unknown) => void,
) =>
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
      testResponse,
    },
  );

const runPassingInteraction = (contract: ContractCaseDefiner) =>
  runCallerStandIn(contract, (returnValue) => {
    expect(returnValue).toEqual(null);
  });

/** A testResponse that fails an assertion, like CORE-RPT-09 */
const runFailingInteraction = (contract: ContractCaseDefiner) =>
  expect(
    runCallerStandIn(contract, (returnValue) => {
      // This assertion is expected to fail
      expect(returnValue).toEqual('This is meant to fail');
    }),
  ).rejects.toMatchObject({ name: 'ContractCaseExpectationsNotMet' });

describe('logging and result printing in the definer', () => {
  // These tests shouldn't touch the committed contracts
  const contractDir = fs.mkdtempSync(path.join(os.tmpdir(), 'case-logging-'));
  afterAll(() => {
    fs.rmSync(contractDir, { recursive: true, force: true });
  });

  const definerConfig: ContractCaseConfig = {
    testRunId: process.env['VITEST_POOL_ID'] || 'VITEST_POOL_ID_WAS_UNDEFINED',
    consumerName: 'logging consumer',
    providerName: 'logging provider',
    contractDir,
    changedContracts: 'OVERWRITE',
    publish: false,
  };

  let printer: RecordingPrinter;
  beforeEach(() => {
    printer = makeRecordingPrinter();
  });

  describe('[CORE-RPT-01] logLevel (definer)', () => {
    const runWithLogLevel = (logLevel: LogLevel) =>
      runPassingInteraction(
        new ContractCaseDefiner(
          { ...definerConfig, logLevel, printResults: false },
          printer,
        ),
      );

    it("[CORE-RPT-01] the printer gets log calls at debug with logLevel 'debug'", async () => {
      await runWithLogLevel('debug');
      expect(printer.logs.filter((l) => l.level === 'debug')).not.toEqual([]);
    });

    it("[CORE-RPT-01] the printer gets no log calls with logLevel 'none'", async () => {
      await runWithLogLevel('none');
      expect(printer.logs).toEqual([]);
    });
  });

  describe('[CORE-RPT-03] printResults (definer)', () => {
    const definerWithPrintResults = (printResults: boolean) =>
      new ContractCaseDefiner(
        { ...definerConfig, logLevel: 'none', printResults },
        printer,
      );

    describe('with printResults true', () => {
      it('[CORE-RPT-03] the printer gets a success test title for a pass', async () => {
        await runPassingInteraction(definerWithPrintResults(true));
        expect(printer.testTitles.map((t) => t.kind)).toEqual(['success']);
        expect(printer.messageErrors).toEqual([]);
      });

      it('[CORE-RPT-03] the printer gets a message error for a failure', async () => {
        await runFailingInteraction(definerWithPrintResults(true));
        expect(printer.messageErrors).toHaveLength(1);
      });
    });

    describe('with printResults false', () => {
      it('[CORE-RPT-03] the printer gets no test title for a pass', async () => {
        await runPassingInteraction(definerWithPrintResults(false));
        expect(printer.testTitles).toEqual([]);
      });

      it('[CORE-RPT-03] the printer gets no message error or test title for a failure', async () => {
        await runFailingInteraction(definerWithPrintResults(false));
        expect(printer.messageErrors).toEqual([]);
        expect(printer.testTitles).toEqual([]);
      });
    });
  });

  // This is specific to the JS wrappers, because the harness is
  describe('the defineContract harness', () => {
    const harnessPrinter = makeRecordingPrinter();

    defineContract(
      { ...definerConfig, logLevel: 'none', printResults: true },
      (contract) => {
        it('runs an interaction', () =>
          expect(runPassingInteraction(contract)).resolves.toBeUndefined());
      },
      undefined,
      undefined,
      harnessPrinter,
    );

    it('sends its results to the given printer', () => {
      expect(harnessPrinter.testTitles.map((t) => t.kind)).toEqual(['success']);
    });
  });
});

describe('logging and result printing in the verifier', () => {
  let printer: RecordingPrinter;
  beforeEach(() => {
    printer = makeRecordingPrinter();
  });

  describe('[CORE-RPT-02] logLevel (verifier)', () => {
    describe("with logLevel 'debug'", () => {
      beforeEach(() =>
        runPassingVerification(printer, {
          logLevel: 'debug',
          printResults: false,
        }),
      );

      it('[CORE-RPT-02] the printer gets log calls at debug', () => {
        expect(printer.logs.filter((l) => l.level === 'debug')).not.toEqual([]);
      });
    });

    describe("with logLevel 'none'", () => {
      beforeEach(() =>
        runPassingVerification(printer, {
          logLevel: 'none',
          printResults: false,
        }),
      );

      it('[CORE-RPT-02] the printer gets no log calls', () => {
        expect(printer.logs).toEqual([]);
      });
    });
  });

  describe('[CORE-RPT-04] printResults (verifier)', () => {
    describe('with printResults true', () => {
      describe('a passing verification', () => {
        beforeEach(() =>
          runPassingVerification(printer, {
            logLevel: 'none',
            printResults: true,
          }),
        );

        it('[CORE-RPT-04] the printer gets a success test title', () => {
          expect(
            printer.testTitles.filter((t) => t.kind === 'success'),
          ).not.toEqual([]);
        });
      });

      describe('a failing verification', () => {
        beforeEach(() =>
          runFailingVerification(printer, {
            logLevel: 'none',
            printResults: true,
          }),
        );

        it('[CORE-RPT-04] the printer gets a match error', () => {
          expect(printer.matchErrors).not.toEqual([]);
        });
      });
    });

    describe('with printResults false', () => {
      describe('a passing verification', () => {
        beforeEach(() =>
          runPassingVerification(printer, {
            logLevel: 'none',
            printResults: false,
          }),
        );

        it('[CORE-RPT-04] the printer gets no test title', () => {
          expect(printer.testTitles).toEqual([]);
        });
      });

      describe('a failing verification', () => {
        beforeEach(() =>
          runFailingVerification(printer, {
            logLevel: 'none',
            printResults: false,
          }),
        );

        it('[CORE-RPT-04] the printer gets no match error', () => {
          expect(printer.matchErrors).toEqual([]);
        });

        it('[CORE-RPT-04] the printer gets no test title', () => {
          expect(printer.testTitles).toEqual([]);
        });
      });
    });
  });
});
