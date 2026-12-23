import { describe, beforeAll } from 'vitest';

import { verifyContract } from './boundaries/vitest/vitest.js';

// [CORE-PLG-02] loadPlugins (verifier)
describe('verification with a loaded plugin', () => {
  verifyContract(
    {
      providerName: 'plugin fixture provider',
      throwOnFail: true,
      // Verify against the contract written locally by the define spec
      contractDir: './case-contracts',
      publish: false,
    },
    (verifier) => {
      beforeAll(() =>
        verifier.loadPlugins('@contract-case/test-plugin-fixture'),
      );
      // The plugin's matcher accepts any value, so this function's return
      // value doesn't need to match the example recorded in the contract
      verifier.registerFunction(
        'returnsPluginMatchedValue',
        () => 'a different value to the example',
      );
    },
  );
});
