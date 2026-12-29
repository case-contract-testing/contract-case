import type {
  ContractCaseVerifierConfig,
  ContractVerifier,
  VerificationResult,
} from '../../index.js';

/**
 * Runs every prepared test, and closes every contract, like the
 * verifyContract harness does. Returns the result for each contract.
 */
export const runVerification = async (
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
