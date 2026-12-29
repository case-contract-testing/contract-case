import { ContractCaseDefiner, willCallFunction } from '../../index.js';
import type {
  ContractCaseConfig,
  FunctionExecutorConfig,
} from '../../index.js';

const testRunId =
  process.env['JEST_WORKER_ID'] || 'JEST_WORKER_ID_WAS_UNDEFINED';

/** Makes a definer that doesn't publish or print results */
export const makeDefiner = (config: ContractCaseConfig): ContractCaseDefiner =>
  new ContractCaseDefiner({
    testRunId,
    publish: 'NEVER',
    printResults: false,
    ...config,
  });

/**
 * Runs the caller stand-in from the DSL test spec: a call to `functionName()`,
 * which returns `returnValue`
 */
export const runCallerStandIn = (
  contract: ContractCaseDefiner,
  returnValue: string | null = null,
  functionName = 'zeroArgs',
): Promise<unknown> =>
  contract.runInteraction(
    {
      definition: willCallFunction({
        arguments: [],
        returnValue,
        functionName,
      }),
    },
    {
      trigger: async (setup: FunctionExecutorConfig) =>
        setup.getFunction(setup.mock.functionHandle)(),
      testResponse: (result) => {
        expect(result).toEqual(returnValue);
      },
    },
  );
