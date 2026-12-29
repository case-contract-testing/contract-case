import { describe, it, expect, beforeEach } from 'vitest';

import { runVerification } from './__tests__/fixtures/runVerification.js';
import {
  FC_CONSUMER,
  FC_INTERACTION_COUNT,
  FC_PROVIDER,
  fcStateHandlers,
  FI_CONSUMER,
  FI_PROVIDER,
  OTHER_FC_CONSUMER,
  registerFcFunctions,
  VERIFIER_FIXTURE_CONTRACTS_DIR,
} from './__tests__/fixtures/verifierFixtureContracts.js';
import { ContractVerifier } from './index.js';

describe('finding contract files', () => {
  // The connector requires a providerName before it will list or prepare
  // contracts, and it filters the listing by that name. So each call lists
  // exactly the contracts for its provider.
  describe('availableContractDescriptions', () => {
    const makeVerifier = (providerName: string) =>
      new ContractVerifier({
        contractDir: VERIFIER_FIXTURE_CONTRACTS_DIR,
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

  describe('filtering by consumer and provider name', () => {
    let verifier: ContractVerifier;
    beforeEach(() => {
      // The constructor's providerName is the function implementer's, so that
      // only the per-run filter selects the function caller contract. The
      // other function caller contract has the same provider, so it's only
      // left out if the consumer name is used too.
      verifier = new ContractVerifier({
        contractDir: VERIFIER_FIXTURE_CONTRACTS_DIR,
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
});
