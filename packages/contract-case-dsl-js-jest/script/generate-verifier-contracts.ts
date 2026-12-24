/*
 * Generates the fixture contracts used by the verifier tests
 * (`src/index.verifier.spec.verify.ts` and `src/index.logging.spec.ts`).
 *
 * These are deliberately separate from `case-contracts/`, so that the verifier
 * tests don't change when the function caller / implementer suites are
 * re-recorded.
 *
 * To regenerate (from the package directory, after building the JS packages):
 *
 *   rm -rf src/__tests__/fixtures/verifier-contracts
 *   CASE_publish=false CASE_MAINTAINER_TESTING_VERSION_OVERRIDE=true \
 *     node --experimental-strip-types script/generate-verifier-contracts.ts
 *
 * It writes two contracts into `src/__tests__/fixtures/verifier-contracts/`:
 *
 * - `function caller` / `function execution`: FN-CD-01, FN-CD-02 and FN-CD-06 style
 *   interactions (FN-CD-06 has states)
 * - `function execution` / `function definer`: an FN-ID-01 style interaction
 */
import type { ContractCaseConfig } from '@contract-case/contract-case-dsl-js';
import {
  ContractCaseDefiner,
  inState,
  willCallFunction,
  willReceiveFunctionCall,
} from '@contract-case/contract-case-dsl-js';

const CONTRACT_DIR = 'src/__tests__/fixtures/verifier-contracts';

type FunctionSetup = {
  mock: { functionHandle: string };
  getFunction: (handle: string) => (...args: unknown[]) => Promise<unknown>;
};

const callMock =
  (...args: unknown[]) =>
  (setup: FunctionSetup) =>
    setup.getFunction(setup.mock.functionHandle)(...args);

const expectValue = (expected: unknown) => (actual: unknown) => {
  if (JSON.stringify(actual) !== JSON.stringify(expected)) {
    throw new Error(
      `Expected ${JSON.stringify(expected)}, but got ${JSON.stringify(actual)}`,
    );
  }
};

const baseConfig: Omit<ContractCaseConfig, 'consumerName' | 'providerName'> = {
  testRunId: 'GENERATE_VERIFIER_CONTRACTS',
  contractDir: CONTRACT_DIR,
  contractsToWrite: ['main'],
  changedContracts: 'OVERWRITE',
  publish: false,
  printResults: false,
};

const writeFunctionCallerContract = async () => {
  const definer = new ContractCaseDefiner({
    ...baseConfig,
    consumerName: 'function caller',
    providerName: 'function execution',
  });

  // FN-CD-01 style
  await definer.runInteraction(
    {
      definition: willCallFunction({
        arguments: [],
        returnValue: null,
        functionName: 'zeroArgs',
      }),
    },
    { trigger: callMock(), testResponse: expectValue(null) },
  );

  // FN-CD-02 style
  await definer.runInteraction(
    {
      definition: willCallFunction({
        arguments: ['example', 2],
        returnValue: 'example2',
        functionName: 'concatenate',
      }),
    },
    { trigger: callMock('example', 2), testResponse: expectValue('example2') },
  );

  // FN-CD-06 style
  await definer.runInteraction(
    {
      states: [
        inState('The map is not null'),
        inState("The key 'foo' is set to 'bar'"),
      ],
      definition: willCallFunction({
        arguments: ['foo'],
        returnValue: 'bar',
        functionName: 'keyValueStore',
      }),
    },
    { trigger: callMock('foo'), testResponse: expectValue('bar') },
  );

  return definer.endRecord();
};

const writeFunctionImplementerContract = async () => {
  const definer = new ContractCaseDefiner({
    ...baseConfig,
    consumerName: 'function execution',
    providerName: 'function definer',
  });

  // FN-ID-01 style
  definer.registerFunction('NO ARG FUNCTION', () => {});
  await definer.runInteraction({
    definition: willReceiveFunctionCall({
      arguments: [],
      returnValue: null,
      functionName: 'NO ARG FUNCTION',
    }),
  });

  return definer.endRecord();
};

const main = async () => {
  const written = [
    await writeFunctionCallerContract(),
    await writeFunctionImplementerContract(),
  ];
  // eslint-disable-next-line no-console
  console.log(JSON.stringify(written, null, 2));
};

main().catch((e) => {
  // eslint-disable-next-line no-console
  console.error(e);
  process.exitCode = 1;
});
