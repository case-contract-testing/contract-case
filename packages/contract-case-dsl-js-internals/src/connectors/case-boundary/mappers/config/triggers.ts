import { inspect } from 'node:util';

import {
  BoundaryResult,
  BoundarySuccess,
  ITriggerFunction,
  BoundarySetupInfo,
} from '@contract-case/case-connector/cjs';
import {
  Trigger,
  TestErrorResponseFunction,
  TestResponseFunction,
  InteractionSetup,
  TriggerGroups,
  ContractCaseConfigurationError,
  ContractCaseCoreError,
  FunctionCompletedExceptionally,
} from '../../../../entities/index.js';
import { mapSuccessWithAny } from '../boundaryResultToJs.js';
import { isAssertionError } from './isAssertionError.js';
import { makeTriggerFailure, makeVerifyFailure } from './triggerFailures.js';

const mapSetup = <C extends Record<string, string>>(
  setup: BoundarySetupInfo,
): InteractionSetup<C> => ({
  mock: setup.mock as C,
  // eslint-disable-next-line @typescript-eslint/no-explicit-any
  getFunction: (name: string): ((...args: unknown[]) => Promise<any>) => {
    const fn = setup.functions[name];
    if (fn == null) {
      throw new ContractCaseConfigurationError(
        `getFunction was asked for '${name}', but it wasn't configured in this Interaction`,
        undefined,
        undefined,
        'UNDOCUMENTED',
      );
    }
    return (...args: unknown[]) =>
      Promise.resolve()
        .then(() => fn(...args.map((a) => JSON.stringify(a))))
        .then((result) => {
          const functionReturn = mapSuccessWithAny(result);
          if (
            functionReturn !== null &&
            typeof functionReturn === 'object' &&
            'success' in functionReturn
          ) {
            return JSON.parse(functionReturn.success as string);
          }
          if (
            functionReturn !== null &&
            typeof functionReturn === 'object' &&
            'errorClassName' in functionReturn &&
            typeof functionReturn.errorClassName === 'string'
          ) {
            const failure = functionReturn as {
              errorClassName: string;
              message?: string;
              errorInternals?: unknown;
            };
            throw new FunctionCompletedExceptionally(
              failure.errorClassName,
              failure.message,
              failure.errorInternals,
            );
          }
          throw new ContractCaseCoreError(
            `The mock function '${name}' returned a result that was neither a success nor an error. This is a bug in the wrapper or the core. The result was: ${JSON.stringify(functionReturn)}`,
            'JS_WRAPPER',
          );
        });
  },
  getStateVariable: (name: string) => {
    const variable = setup.stateVariables[name];
    if (variable == null) {
      throw new ContractCaseConfigurationError(
        `getStateVariable was asked for '${name}', but it wasn't present in the setup`,
        undefined,
        undefined,
        'BAD_INTERACTION_DEFINITION',
      );
    }
    try {
      return JSON.parse(variable);
    } catch (e) {
      throw new ContractCaseCoreError(
        `getStateVariable failed to parse the variable '${name}', which was: ${variable}\n\nOriginal Error: ${(e as Error).message}`,
        'mapSetup',
      );
    }
  },
});

/**
 * Calls the trigger so that errors thrown synchronously are treated the same
 * way as rejected promises
 */
const callTrigger = <R, C extends Record<string, string>>(
  trigger: Trigger<R, C>,
  setup: InteractionSetup<C>,
): Promise<R> => Promise.resolve().then(() => trigger(setup));

const mapTestResult = (
  test: () => Promise<unknown> | void,
): Promise<BoundaryResult> =>
  Promise.resolve()
    .then(test)
    .then(() => new BoundarySuccess(), makeVerifyFailure);

/**
 * Combines a trigger that is expected to fail with the function that tests its
 * error.
 *
 * An assertion failure in the trigger isn't passed to the `testErrorFunction`,
 * because it's a failure of the user's test, and not the error that the code
 * under test produced.
 */
export const mapFailingTrigger =
  <R, C extends Record<string, string>>(
    trigger: Trigger<R, C>,
    testErrorFunction: TestErrorResponseFunction<C>,
  ) =>
  (setup: BoundarySetupInfo): Promise<BoundaryResult> =>
    callTrigger(trigger, mapSetup<C>(setup)).then<
      BoundaryResult,
      BoundaryResult
    >(
      (data) =>
        makeTriggerFailure(
          new Error(
            `Expected the trigger to throw an error, but it returned successfully. The result was: ${inspect(data)}`,
          ),
        ),
      (error) =>
        isAssertionError(error)
          ? makeTriggerFailure(error)
          : mapTestResult(() => testErrorFunction(error, mapSetup<C>(setup))),
    );

export const mapSuccessTrigger =
  <R, C extends Record<string, string>>(
    trigger: Trigger<R, C>,
    testResponseFunction: TestResponseFunction<R, C>,
  ) =>
  (setup: BoundarySetupInfo): Promise<BoundaryResult> =>
    callTrigger(trigger, mapSetup<C>(setup)).then<
      BoundaryResult,
      BoundaryResult
    >(
      (data) =>
        mapTestResult(() => testResponseFunction(data, mapSetup<C>(setup))),
      makeTriggerFailure,
    );

export const mapTriggers = (
  triggers: TriggerGroups,
): Record<string, ITriggerFunction> =>
  Object.entries(triggers.groups)
    .map(([requestName, triggerPairings]) => [
      ...(triggerPairings.testErrorResponses
        ? Object.entries(triggerPairings.testErrorResponses)
            .map(([responseName, testErrorFunction]) => ({
              [`${requestName}::${responseName}`]: {
                trigger: mapFailingTrigger(
                  triggerPairings.trigger,
                  testErrorFunction,
                ),
              },
            }))
            .flat()
        : []),
      ...(triggerPairings.testResponses
        ? Object.entries(triggerPairings.testResponses)
            .map(([responseName, testResponseFunction]) => ({
              [`${requestName}::${responseName}`]: {
                trigger: mapSuccessTrigger(
                  triggerPairings.trigger,
                  testResponseFunction,
                ),
              },
            }))
            .flat()
        : []),
    ])
    .flat()
    .reduce((acc, curr) => ({ ...acc, ...curr }), {});
