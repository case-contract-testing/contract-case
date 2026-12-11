import { describe, it, expect, beforeEach } from 'vitest';

import { ContractVerifier } from './index.js';
import type { ContractCaseVerifierConfig, StateHandlers } from './index.js';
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

/** A passing verification, like VER-01 */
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

/** A failing verification that doesn't throw, like VER-08 */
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

describe('logging and result printing in the verifier', () => {
  let printer: RecordingPrinter;
  beforeEach(() => {
    printer = makeRecordingPrinter();
  });

  describe('[LOG-02] logLevel (verifier)', () => {
    describe("with logLevel 'debug'", () => {
      beforeEach(() =>
        runPassingVerification(printer, {
          logLevel: 'debug',
          printResults: false,
        }),
      );

      it('[LOG-02] the printer gets log calls at debug', () => {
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

      it('[LOG-02] the printer gets no log calls', () => {
        expect(printer.logs).toEqual([]);
      });
    });
  });

  describe('[LOG-04] printResults (verifier)', () => {
    describe('with printResults true', () => {
      describe('a passing verification', () => {
        beforeEach(() =>
          runPassingVerification(printer, {
            logLevel: 'none',
            printResults: true,
          }),
        );

        it('[LOG-04] the printer gets a success test title', () => {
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

        it('[LOG-04] the printer gets a match error', () => {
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

        it('[LOG-04] the printer gets no test title', () => {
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

        it('[LOG-04] the printer gets no match error', () => {
          expect(printer.matchErrors).toEqual([]);
        });

        it('[LOG-04] the printer gets no test title', () => {
          expect(printer.testTitles).toEqual([]);
        });
      });
    });
  });
});
