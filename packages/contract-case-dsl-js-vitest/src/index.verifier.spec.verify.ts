import { describe, it, expect, beforeEach } from 'vitest';

import { ContractVerifier } from './index.js';
import type {
  ContractCaseVerifierConfig,
  StateHandlers,
  VerificationHandle,
} from './index.js';

// These contracts are committed fixtures, so that these tests don't depend on
// the function caller suites. See script/generate-verifier-contracts.ts for
// how to regenerate them.
const VERIFIER_CONTRACTS = './src/__tests__/fixtures/verifier-contracts';

const FC_CONSUMER = 'function caller';
const FC_PROVIDER = 'function execution';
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
 * verifyContract harness does.
 */
const runVerification = async (
  verifier: ContractVerifier,
  configOverrides: Partial<ContractCaseVerifierConfig> = {},
): Promise<VerificationHandle[]> => {
  const contracts = verifier.prepareVerificationTests(configOverrides);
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
  return contracts;
};

describe('verifier features', () => {
  describe('[VER-09] missing state handlers', () => {
    let verifier: ContractVerifier;
    beforeEach(() => {
      verifier = new ContractVerifier({ ...baseConfig, throwOnFail: true });
      registerFcFunctions(verifier);
    });

    it('[VER-09] fails with a ContractCaseConfigurationError', async () => {
      await expect(runVerification(verifier)).rejects.toMatchObject({
        name: 'ContractCaseConfigurationError',
        contractCaseErrorCode: 'MISSING_STATE_HANDLER',
      });
    });
  });

  // The connector requires a providerName before it will list or prepare
  // contracts, and it filters the listing by that name. So the directory's
  // two contracts (which have different providers) can't be listed by one
  // call. Instead, each call lists exactly the pair for its provider.
  describe('[VER-13] availableContractDescriptions', () => {
    const makeVerifier = (providerName: string) =>
      new ContractVerifier({
        contractDir: VERIFIER_CONTRACTS,
        providerName,
        publish: false,
        logLevel: 'none',
        printResults: false,
      });

    it('[VER-13] lists exactly the function caller contract for its provider', () => {
      expect(makeVerifier(FC_PROVIDER).availableContractDescriptions()).toEqual(
        [{ consumerName: FC_CONSUMER, providerName: FC_PROVIDER }],
      );
    });

    it('[VER-13] lists exactly the function implementer contract for its provider', () => {
      expect(makeVerifier(FI_PROVIDER).availableContractDescriptions()).toEqual(
        [{ consumerName: FI_CONSUMER, providerName: FI_PROVIDER }],
      );
    });
  });

  describe('[VER-14] filtering by consumer and provider name', () => {
    let verifier: ContractVerifier;
    beforeEach(() => {
      // The constructor's providerName is the function implementer's, so that
      // only the per-run filter selects the function caller contract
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

    it("[VER-14] prepares only the function caller contract's interactions", () => {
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

    it('[VER-14] the filtered verification passes', async () => {
      await expect(
        runVerification(verifier, {
          consumerName: FC_CONSUMER,
          providerName: FC_PROVIDER,
        }),
      ).resolves.toHaveLength(1);
    });
  });

  describe('[VER-15] per-run config overrides', () => {
    let verifier: ContractVerifier;
    beforeEach(() => {
      verifier = new ContractVerifier({
        ...baseConfig,
        stateHandlers: fcStateHandlers(),
        throwOnFail: false,
      });
      registerWronglyBehavingFcFunctions(verifier);
    });

    it('[VER-15] does not throw with the constructor config alone', async () => {
      await expect(runVerification(verifier)).resolves.toHaveLength(1);
    });

    it('[VER-15] throws when throwOnFail is overridden per run', async () => {
      await expect(
        runVerification(verifier, { throwOnFail: true }),
      ).rejects.toMatchObject({
        name: 'ContractCaseExpectationsNotMet',
      });
    });
  });

  describe('[VER-16] function not registered at verification', () => {
    let verifier: ContractVerifier;
    beforeEach(() => {
      verifier = new ContractVerifier({
        ...baseConfig,
        stateHandlers: fcStateHandlers(),
        throwOnFail: true,
      });
      registerFcFunctions(verifier, { skip: ['concatenate'] });
    });

    it('[VER-16] fails with a ContractCaseConfigurationError', async () => {
      await expect(runVerification(verifier)).rejects.toMatchObject({
        name: 'ContractCaseConfigurationError',
        contractCaseErrorCode: 'MISSING_REGISTERED_FUNCTION',
      });
    });
  });
});
