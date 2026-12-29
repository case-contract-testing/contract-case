import { describe, it, expect, beforeEach } from 'vitest';

import { makeFunctionCallerFunctions } from './__tests__/fixtures/functionCallerFunctions.js';
import { runVerification } from './__tests__/fixtures/runVerification.js';
import {
  FC_CONSUMER,
  FC_PROVIDER,
  fcStateHandlers,
  fcVerifierConfig,
  registerFcFunctions,
  registerWronglyBehavingFcFunctions,
} from './__tests__/fixtures/verifierFixtureContracts.js';
import { ContractVerifier } from './index.js';

describe('verifier configuration and lifecycle', () => {
  describe("config in the verifier's constructor", () => {
    it('[CORE-CFG-04] passes with all of the config in the constructor, and none per run', async () => {
      const { stateHandlers, registerAll } = makeFunctionCallerFunctions();
      // Verifies the main function caller contract, as FN-IV-01 does.
      //
      // verifyContract gives its config to the constructor and to the run, so
      // this uses the ContractVerifier class
      const verifier = new ContractVerifier({
        consumerName: FC_CONSUMER,
        providerName: FC_PROVIDER,
        publish: false,
        printResults: false,
        throwOnFail: true,
        stateHandlers,
      });
      registerAll(verifier);

      const results = await runVerification(verifier);
      expect(results.length).toBeGreaterThan(0);
      results.forEach((result) => {
        expect(result.compatibility).toBe('COMPATIBLE');
      });
    });
  });

  describe('per-run config overrides', () => {
    let verifier: ContractVerifier;
    beforeEach(() => {
      verifier = new ContractVerifier({
        ...fcVerifierConfig,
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

  describe('throwOnFail: false', () => {
    let verifier: ContractVerifier;
    beforeEach(() => {
      verifier = new ContractVerifier({
        ...fcVerifierConfig,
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

  describe('prepared verification and its result', () => {
    let verifier: ContractVerifier;
    beforeEach(() => {
      verifier = new ContractVerifier({
        ...fcVerifierConfig,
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
});
