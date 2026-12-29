import * as fs from 'node:fs';
import * as os from 'node:os';
import * as path from 'node:path';

import { describe, it, expect, afterAll, afterEach, beforeEach } from 'vitest';

import {
  ContractCaseDefiner,
  ContractVerifier,
  changeLogLevel,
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
import { runVerification } from './__tests__/fixtures/runVerification.js';
import { FC_INTERACTION_COUNT } from './__tests__/fixtures/verifierFixtureContracts.js';

// These contracts are committed fixtures, so that these tests don't depend on
// the function caller suites. They are written by
// index.fix.define.spec.ts.
const VERIFIER_FIXTURE_CONTRACTS_DIR = './verifier-fixture-contracts';

const baseConfig: ContractCaseVerifierConfig = {
  contractDir: VERIFIER_FIXTURE_CONTRACTS_DIR,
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

const resultsPrintedTo = ({
  testTitles,
  messageErrors,
  matchErrors,
}: RecordingPrinter) => ({ testTitles, messageErrors, matchErrors });

const NO_PRINTED_RESULTS = {
  testTitles: [],
  messageErrors: [],
  matchErrors: [],
};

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

  describe('logLevel (definer)', () => {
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

  describe('printResults (definer)', () => {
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
        expect(printer.matchErrors).toEqual([]);
      });

      it('[CORE-RPT-03] the printer gets a message error for a failing testResponse', async () => {
        await runFailingInteraction(definerWithPrintResults(true));
        expect(printer.messageErrors).toHaveLength(1);
        expect(printer.matchErrors).toEqual([]);
      });
    });

    describe('with printResults false', () => {
      it('[CORE-RPT-03] the printer gets no test titles or errors for a pass', async () => {
        await runPassingInteraction(definerWithPrintResults(false));
        expect(resultsPrintedTo(printer)).toEqual(NO_PRINTED_RESULTS);
      });

      it('[CORE-RPT-03] the printer gets no test titles or errors for a failing testResponse', async () => {
        await runFailingInteraction(definerWithPrintResults(false));
        expect(resultsPrintedTo(printer)).toEqual(NO_PRINTED_RESULTS);
      });
    });
  });
});

describe('logging and result printing in the verifier', () => {
  let printer: RecordingPrinter;
  beforeEach(() => {
    printer = makeRecordingPrinter();
  });

  describe('logLevel (verifier)', () => {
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

  describe('printResults (verifier)', () => {
    describe('with printResults true', () => {
      describe('a passing verification', () => {
        beforeEach(() =>
          runPassingVerification(printer, {
            logLevel: 'none',
            printResults: true,
          }),
        );

        it('[CORE-RPT-04] the printer gets a success test title for each pass', () => {
          expect(printer.testTitles.map((t) => t.kind)).toEqual(
            Array(FC_INTERACTION_COUNT).fill('success'),
          );
          expect(printer.messageErrors).toEqual([]);
          expect(printer.matchErrors).toEqual([]);
        });
      });

      describe('a failing verification', () => {
        beforeEach(() =>
          runFailingVerification(printer, {
            logLevel: 'none',
            printResults: true,
          }),
        );

        it('[CORE-RPT-04] the printer gets a match error for each wrong return value', () => {
          expect(printer.matchErrors).toHaveLength(FC_INTERACTION_COUNT);
          expect(printer.messageErrors).toEqual([]);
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

        it('[CORE-RPT-04] the printer gets no test titles or errors for a pass', () => {
          expect(resultsPrintedTo(printer)).toEqual(NO_PRINTED_RESULTS);
        });
      });

      describe('a failing verification', () => {
        beforeEach(() =>
          runFailingVerification(printer, {
            logLevel: 'none',
            printResults: false,
          }),
        );

        it('[CORE-RPT-04] the printer gets no test titles or errors for a wrong return value', () => {
          expect(resultsPrintedTo(printer)).toEqual(NO_PRINTED_RESULTS);
        });
      });
    });
  });
});

describe('changeLogLevel', () => {
  let contractDir: string;
  let printer: RecordingPrinter;

  beforeEach(() => {
    contractDir = fs.mkdtempSync(path.join(os.tmpdir(), 'case-log-level-'));
    printer = makeRecordingPrinter();
  });

  afterEach(() => {
    fs.rmSync(contractDir, { recursive: true, force: true });
  });

  /**
   * FN-CD-02, with the log level changed for the first argument.
   */
  const defineWithLogLevel = async (level: LogLevel) => {
    const definer = new ContractCaseDefiner(
      {
        consumerName: 'change log level consumer',
        providerName: 'change log level provider',
        contractDir,
        changedContracts: 'OVERWRITE',
        testRunId: 'change-log-level',
        publish: 'NEVER',
        logLevel: 'none',
        printResults: false,
      },
      printer,
    );
    await definer.runInteraction(
      {
        definition: willCallFunction({
          arguments: [changeLogLevel(level, 'example'), 2],
          returnValue: 'example2',
          functionName: 'concatenate',
        }),
      },
      {
        trigger: async (setup: FunctionExecutorConfig) =>
          setup.getFunction(setup.mock.functionHandle)('example', 2),
        testResponse: (result) => {
          expect(result).toBe('example2');
        },
      },
    );
    await definer.endRecord();
  };

  it('[CORE-RPT-05] the printer gets log calls only while that matcher runs', async () => {
    // Each matcher only logs at deepMaintainerDebug, see MaintainerLogs.md
    await defineWithLogLevel('deepMaintainerDebug');

    expect(printer.logs).not.toEqual([]);
    // The wrapped matcher is the first argument, so its location is the
    // arguments' location, then [0], then the location that changeLogLevel adds.
    // The arguments' own location can end with :and[0], so we need to look at
    // the ] before the [0] too.
    expect(
      printer.logs.filter(
        ({ location }) => !location.endsWith('][0]:cascadingContext'),
      ),
    ).toEqual([]);
  });

  it("[CORE-RPT-05] the printer gets no log calls if the level is still 'none'", async () => {
    await defineWithLogLevel('none');
    expect(printer.logs).toEqual([]);
  });
});
