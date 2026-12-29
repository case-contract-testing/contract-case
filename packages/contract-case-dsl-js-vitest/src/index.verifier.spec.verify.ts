import { describe, it, expect, beforeEach } from 'vitest';

import { ContractVerifier } from './index.js';
import type {
  ContractCaseVerifierConfig,
  StateHandlers,
  VerificationResult,
} from './index.js';

// These contracts are committed fixtures, so that these tests don't depend on
// the function caller suites. They are written by
// index.verifier.fixture.define.spec.ts.
const VERIFIER_CONTRACTS = './verifier-fixture-contracts';

const FC_CONSUMER = 'function caller';
const FC_PROVIDER = 'function execution';
// Another consumer of the same provider
const OTHER_FC_CONSUMER = 'other function caller';
const FI_CONSUMER = 'function execution';
const FI_PROVIDER = 'function definer';

// The number of interactions in the fixture function caller contract
const FC_INTERACTION_COUNT = 3;

const baseConfig: ContractCaseVerifierConfig = {
  contractDir: VERIFIER_CONTRACTS,
  consumerName: FC_CONSUMER,
  providerName: FC_PROVIDER,
  publish: false,
  // Don't print logs or results, otherwise expected failures pollute the
  // test output
  logLevel: 'none',
  printResults: false,
};

const fcStateHandlers = (): StateHandlers => {
  const store = new Map<string, string>();
  return {
    'The map is not null': () => {
      store.clear();
    },
    "The key 'foo' is set to 'bar'": () => {
      store.set('foo', 'bar');
    },
  };
};

const registerFcFunctions = (
  verifier: ContractVerifier,
  { skip = [] }: { skip?: string[] } = {},
) => {
  const functions: Record<string, (...args: unknown[]) => unknown> = {
    zeroArgs: () => null,
    concatenate: (a, b) => `${a}${b}`,
    keyValueStore: (key) => (key === 'foo' ? 'bar' : undefined),
  };
  Object.entries(functions)
    .filter(([name]) => !skip.includes(name))
    .forEach(([name, fn]) => verifier.registerFunction(name, fn));
};

const registerWronglyBehavingFcFunctions = (verifier: ContractVerifier) => {
  verifier.registerFunction('zeroArgs', () => 'not null');
  verifier.registerFunction('concatenate', () => 'not the concatenation');
  verifier.registerFunction('keyValueStore', () => 'not bar');
};

/**
 * Runs every prepared test, and closes every contract, like the
 * verifyContract harness does. Returns the result for each contract.
 */
const runVerification = async (
  verifier: ContractVerifier,
  configOverrides: Partial<ContractCaseVerifierConfig> = {},
): Promise<VerificationResult[]> => {
  const results: VerificationResult[] = [];
  const contracts = verifier.prepareVerificationTests(configOverrides);
  // eslint-disable-next-line no-restricted-syntax
  for (const contract of contracts) {
    // eslint-disable-next-line no-restricted-syntax
    for (const test of contract.testHandles) {
      // eslint-disable-next-line no-await-in-loop
      await verifier.runPreparedTest(test);
    }
    results.push(
      // eslint-disable-next-line no-await-in-loop
      await verifier.closePreparedVerification(contract.contractIndex),
    );
  }
  return results;
};

describe('verifier features', () => {
  describe('[CORE-STATE-16] missing state handlers', () => {
    let verifier: ContractVerifier;
    beforeEach(() => {
      verifier = new ContractVerifier({ ...baseConfig, throwOnFail: true });
      registerFcFunctions(verifier);
    });

    it('[CORE-STATE-16] fails with a ContractCaseConfigurationError', async () => {
      await expect(runVerification(verifier)).rejects.toMatchObject({
        name: 'ContractCaseConfigurationError',
        contractCaseErrorCode: 'MISSING_STATE_HANDLER',
      });
    });
  });

  // The connector requires a providerName before it will list or prepare
  // contracts, and it filters the listing by that name. So each call lists
  // exactly the contracts for its provider.
  describe('[CORE-FILE-08] availableContractDescriptions', () => {
    const makeVerifier = (providerName: string) =>
      new ContractVerifier({
        contractDir: VERIFIER_CONTRACTS,
        providerName,
        publish: false,
        logLevel: 'none',
        printResults: false,
      });

    it('[CORE-FILE-08] lists both function caller contracts for their provider', () => {
      const contracts =
        makeVerifier(FC_PROVIDER).availableContractDescriptions();
      expect(contracts).toHaveLength(2);
      expect(contracts).toEqual(
        expect.arrayContaining([
          { consumerName: FC_CONSUMER, providerName: FC_PROVIDER },
          { consumerName: OTHER_FC_CONSUMER, providerName: FC_PROVIDER },
        ]),
      );
    });

    it('[CORE-FILE-08] lists exactly the function implementer contract for its provider', () => {
      expect(makeVerifier(FI_PROVIDER).availableContractDescriptions()).toEqual(
        [{ consumerName: FI_CONSUMER, providerName: FI_PROVIDER }],
      );
    });
  });

  describe('[CORE-FILE-09] filtering by consumer and provider name', () => {
    let verifier: ContractVerifier;
    beforeEach(() => {
      // The constructor's providerName is the function implementer's, so that
      // only the per-run filter selects the function caller contract. The
      // other function caller contract has the same provider, so it's only
      // left out if the consumer name is used too.
      verifier = new ContractVerifier({
        contractDir: VERIFIER_CONTRACTS,
        providerName: FI_PROVIDER,
        publish: false,
        logLevel: 'none',
        printResults: false,
        throwOnFail: true,
        stateHandlers: fcStateHandlers(),
      });
      registerFcFunctions(verifier);
    });

    it("[CORE-FILE-09] prepares only the function caller contract's interactions", () => {
      const contracts = verifier.prepareVerificationTests({
        consumerName: FC_CONSUMER,
        providerName: FC_PROVIDER,
      });
      expect(contracts.map((contract) => contract.description)).toEqual([
        { consumerName: FC_CONSUMER, providerName: FC_PROVIDER },
      ]);
      expect(
        contracts.flatMap((contract) => contract.testHandles),
      ).toHaveLength(FC_INTERACTION_COUNT);
    });

    it('[CORE-FILE-09] the filtered verification passes', async () => {
      await expect(
        runVerification(verifier, {
          consumerName: FC_CONSUMER,
          providerName: FC_PROVIDER,
        }),
      ).resolves.toHaveLength(1);
    });
  });

  describe('[CORE-CFG-05] per-run config overrides', () => {
    let verifier: ContractVerifier;
    beforeEach(() => {
      verifier = new ContractVerifier({
        ...baseConfig,
        stateHandlers: fcStateHandlers(),
        throwOnFail: false,
      });
      registerWronglyBehavingFcFunctions(verifier);
    });

    it('[CORE-CFG-05] does not throw with the constructor config alone', async () => {
      await expect(runVerification(verifier)).resolves.toHaveLength(1);
    });

    it('[CORE-CFG-05] throws when throwOnFail is overridden per run', async () => {
      await expect(
        runVerification(verifier, { throwOnFail: true }),
      ).rejects.toMatchObject({
        name: 'ContractCaseExpectationsNotMet',
      });
    });
  });

  describe('[CORE-CFG-08] throwOnFail: false', () => {
    let verifier: ContractVerifier;
    beforeEach(() => {
      verifier = new ContractVerifier({
        ...baseConfig,
        stateHandlers: {
          'The map is not null': () => {},
          "The key 'foo' is set to 'bar'": () => {},
        },
        throwOnFail: false,
      });
      registerWronglyBehavingFcFunctions(verifier);
    });

    it("[CORE-CFG-08] doesn't throw, and the result is INCOMPATIBLE", async () => {
      await expect(runVerification(verifier)).resolves.toMatchObject([
        { compatibility: 'INCOMPATIBLE' },
      ]);
    });
  });

  describe('[CORE-CFG-09] prepared verification and its result', () => {
    let verifier: ContractVerifier;
    beforeEach(() => {
      verifier = new ContractVerifier({
        ...baseConfig,
        stateHandlers: fcStateHandlers(),
        throwOnFail: true,
      });
      registerFcFunctions(verifier);
    });

    it('[CORE-CFG-09] describes the contract that was verified', async () => {
      await expect(runVerification(verifier)).resolves.toEqual([
        {
          consumerSlug: 'function-caller',
          providerSlug: 'function-execution',
          description: { consumerName: FC_CONSUMER, providerName: FC_PROVIDER },
          contractPath: expect.stringContaining(
            'function-caller-main.case.json',
          ),
          metadata: expect.objectContaining({
            _case: expect.objectContaining({ version: expect.any(String) }),
          }),
          compatibility: 'COMPATIBLE',
        },
      ]);
    });
  });

  describe('[FN-IV-02] function not registered at verification', () => {
    let verifier: ContractVerifier;
    beforeEach(() => {
      verifier = new ContractVerifier({
        ...baseConfig,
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
});
