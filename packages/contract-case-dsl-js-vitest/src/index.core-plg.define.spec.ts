import { describe, it, expect, beforeAll } from 'vitest';
import {
  ContractCaseDefiner,
  willCallFunction,
  FunctionExecutorConfig,
  defineContract,
} from './index.js';
import { makeDefiner } from './__tests__/fixtures/callerStandIn.js';

// This matcher is provided by the fixture plugin (which lives in
// case-connector/test-fixtures). It accepts any actual value, and strips to
// the example 'stripped-by-default-export'.
const fixturePluginMatcher = {
  '_case:matcher:type': 'test-fixture:default-export:Matcher',
};

describe('definition with a loaded plugin', () => {
  defineContract(
    {
      consumerName: 'plugin fixture consumer',
      providerName: 'plugin fixture provider',
      changedContracts: 'OVERWRITE',
      publish: false,
    },
    (contract) => {
      beforeAll(() =>
        contract.loadPlugins('@contract-case/test-plugin-fixture'),
      );

      describe('an interaction that uses a plugin-provided matcher', () => {
        it('[CORE-PLG-01] strips and matches with the plugin matcher', () =>
          contract.runInteraction(
            {
              definition: willCallFunction({
                arguments: [],
                returnValue: fixturePluginMatcher,
                functionName: 'returnsPluginMatchedValue',
              }),
            },
            {
              trigger: async (setup: FunctionExecutorConfig) =>
                setup.getFunction(setup.mock.functionHandle)(),
              testResponse: (returnValue) => {
                expect(returnValue).toEqual('stripped-by-default-export');
              },
            },
          ));
      });
    },
  );
});

describe('the ways of packaging a plugin', () => {
  // These never call endRecord(), so they don't write a contract
  const makePackagingDefiner = () =>
    new ContractCaseDefiner({
      consumerName: 'plugin packaging consumer',
      providerName: 'plugin packaging provider',
      testRunId:
        process.env['VITEST_POOL_ID'] || 'VITEST_POOL_ID_WAS_UNDEFINED',
      publish: 'NEVER',
      printResults: false,
    });

  // The default export is CORE-PLG-01
  ['module-exports', 'esm-default', 'named-exports'].forEach((entryPoint) => {
    it(`[CORE-PLG-04] loads a plugin packaged as ${entryPoint}`, async () => {
      const contract = makePackagingDefiner();
      await contract.loadPlugins(
        `@contract-case/test-plugin-fixture/${entryPoint}`,
      );

      const returnValues: unknown[] = [];
      await contract.runInteraction(
        {
          definition: willCallFunction({
            arguments: [],
            returnValue: {
              '_case:matcher:type': `test-fixture:${entryPoint}:Matcher`,
            },
            functionName: 'returnsPluginMatchedValue',
          }),
        },
        {
          trigger: async (setup: FunctionExecutorConfig) =>
            setup.getFunction(setup.mock.functionHandle)(),
          testResponse: (returnValue) => {
            returnValues.push(returnValue);
          },
        },
      );
      expect(returnValues).toEqual([`stripped-by-${entryPoint}`]);
    });
  });

  it("[CORE-PLG-05] fails to load a package that isn't a plugin", async () => {
    const packageName = '@contract-case/test-plugin-fixture/not-a-plugin';
    await expect(
      makePackagingDefiner().loadPlugins(packageName),
    ).rejects.toMatchObject({
      name: 'ContractCaseConfigurationError',
      contractCaseErrorCode: 'INVALID_PLUGIN_MODULE',
      message: expect.stringContaining(packageName),
    });
  });
});

describe('loading a plugin that is not installed', () => {
  it('[CORE-PLG-03] fails with a configuration error that names the package', async () => {
    // This never calls endRecord(), so it doesn't write a contract
    const contract = makeDefiner({
      consumerName: 'missing plugin consumer',
      providerName: 'missing plugin provider',
    });
    const error = await contract
      .loadPlugins('definitely-not-an-installed-plugin')
      .then(
        () => undefined,
        (e: unknown) => e,
      );
    expect(error).toMatchObject({ name: 'ContractCaseConfigurationError' });
    expect((error as Error).message).toContain(
      'definitely-not-an-installed-plugin',
    );
  });
});
