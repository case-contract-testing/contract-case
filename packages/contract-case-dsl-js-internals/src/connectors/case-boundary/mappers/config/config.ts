import { ContractCaseBoundaryConfig } from '@contract-case/case-connector/cjs';
import {
  ContractCaseConfig,
  ContractCaseVerifierConfig,
  IndividualFailedTestConfig,
  IndividualSuccessTestConfig,
} from '../../../../entities/config.js';
import { mapStateHandlers } from './state/state.js';
import {
  mapTriggers,
  mapSuccessTrigger,
  mapFailingTrigger,
} from './triggers.js';
import { ContractCaseConfigurationError } from '../../../../entities/index.js';

const mapPublish = (publish: ContractCaseConfig['publish']) => {
  if (publish === true) return 'ALWAYS';
  if (publish === false) return 'NEVER';
  return publish;
};

export const mapConfig = ({
  publish,
  stateHandlers,
  triggers,
  testRunId,
  ...rest
}: ContractCaseVerifierConfig): ContractCaseBoundaryConfig => ({
  ...(publish !== undefined ? { publish: mapPublish(publish) } : {}),
  ...(stateHandlers !== undefined
    ? { stateHandlers: mapStateHandlers(stateHandlers) }
    : {}),
  ...(triggers !== undefined ? { triggerAndTests: mapTriggers(triggers) } : {}),
  ...(testRunId !== undefined
    ? { testRunId }
    : { testRunId: 'test-run-id-missing' }),
  ...rest,
  internals: {},
});

export const mapSuccessConfig = <R, C extends Record<string, string>>({
  trigger,
  testResponse,
  ...config
}: ContractCaseConfig &
  IndividualSuccessTestConfig<R, C>): ContractCaseBoundaryConfig => {
  if (trigger && !testResponse) {
    throw new ContractCaseConfigurationError(
      'If specifying a trigger function, you must also specify a testResponse function',
      undefined,
      undefined,
      'MISSING_TEST_FUNCTION',
    );
  }

  if (trigger === undefined && testResponse !== undefined) {
    throw new ContractCaseConfigurationError(
      'If specifying a testResponse function, you must also specify a trigger function',
      undefined,
      undefined,
      'INVALID_CONFIG',
    );
  }
  return {
    ...mapConfig(config),
    ...(trigger && testResponse
      ? {
          triggerAndTest: {
            trigger: mapSuccessTrigger<R, C>(trigger, testResponse),
          },
        }
      : {}),
  };
};

export const mapFailingConfig = <R, C extends Record<string, string>>({
  trigger,
  testErrorResponse,
  ...config
}: ContractCaseConfig &
  IndividualFailedTestConfig<R, C>): ContractCaseBoundaryConfig => {
  if (trigger && !testErrorResponse) {
    throw new ContractCaseConfigurationError(
      'If specifying a trigger function, you must also specify a testErrorResponse function',
      undefined,
      undefined,
      'MISSING_TEST_FUNCTION',
    );
  }
  return {
    ...mapConfig(config),
    ...(trigger && testErrorResponse
      ? {
          triggerAndTest: {
            trigger: mapFailingTrigger<R, C>(trigger, testErrorResponse),
          },
        }
      : {}),
  };
};
