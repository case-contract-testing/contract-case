import { describe, it, expect } from 'vitest';

// These imports are from Case
import { ContractCaseDefiner } from './index.js';

describe('[CORE-CFG-01] defining a contract with no interactions', () => {
  const makeDefiner = () =>
    new ContractCaseDefiner({
      testRunId:
        process.env['VITEST_POOL_ID'] || 'VITEST_POOL_ID_WAS_UNDEFINED',
      consumerName: 'empty contract consumer',
      providerName: 'empty contract provider',
    });

  it('[CORE-CFG-01] fails to write the contract with a NO_INTERACTIONS_DEFINED error code', async () => {
    await expect(makeDefiner().endRecord()).rejects.toMatchObject({
      contractCaseErrorCode: 'NO_INTERACTIONS_DEFINED',
    });
  });

  it('[CORE-CFG-01] fails with a ContractCaseConfigurationError', async () => {
    await expect(makeDefiner().endRecord()).rejects.toMatchObject({
      name: 'ContractCaseConfigurationError',
    });
  });
});
