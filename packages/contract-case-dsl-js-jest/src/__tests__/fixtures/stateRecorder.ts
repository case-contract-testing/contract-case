import type { StateHandlers } from '../../index.js';

type HandlerOptions = {
  /** Put in front of each recorded call, to tell two handlers for one state apart */
  label?: string;
  /** Called during setup. Whatever it returns becomes the state variables */
  onSetup?: () => Record<string, unknown> | void;
  /** Called during teardown */
  onTeardown?: () => void;
};

export type StateRecorder = {
  /** Everything recorded so far, in order */
  calls: string[];
  /** Call this from the trigger, registered function or example server */
  recordInteraction: () => void;
  /** Makes a handler that is only a setup function */
  setupOnly: (stateName: string, options?: HandlerOptions) => StateHandlers;
  /** Makes a handler with a setup and a teardown */
  setupAndTeardown: (
    stateName: string,
    options?: HandlerOptions,
  ) => StateHandlers;
};

/**
 * The recording state handler from the DSL test spec. It records calls, in
 * order, to a list that the test can read.
 */
export const makeStateRecorder = (): StateRecorder => {
  const calls: string[] = [];

  const recordingSetup =
    (stateName: string, { label, onSetup }: HandlerOptions) =>
    () => {
      calls.push(`${label ? `${label}:` : ''}setup:${stateName}`);
      return onSetup?.();
    };

  return {
    calls,

    recordInteraction: () => {
      calls.push('interaction');
    },

    setupOnly: (stateName, options = {}) => ({
      [stateName]: recordingSetup(stateName, options),
    }),

    setupAndTeardown: (stateName, options = {}) => ({
      [stateName]: {
        setup: recordingSetup(stateName, options),
        teardown: () => {
          calls.push(
            `${options.label ? `${options.label}:` : ''}teardown:${stateName}`,
          );
          options.onTeardown?.();
        },
      },
    }),
  };
};
