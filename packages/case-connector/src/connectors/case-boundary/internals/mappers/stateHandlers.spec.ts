import { describe, expect, it } from 'vitest';
import {
  BoundaryFailure,
  BoundaryFailureKindConstants,
  BoundaryResult,
  BoundaryStateHandler,
  BoundarySuccess,
} from '../boundary/index.js';
import { mapStateHandlers } from './stateHandlers.js';

const STATE_NAME = 'Some state';

const mapHandler = (results: {
  setup?: BoundaryResult;
  teardown?: BoundaryResult;
}) => {
  const handler = mapStateHandlers({
    [STATE_NAME]: {
      setup: async () => results.setup ?? new BoundarySuccess(),
      teardown: async () => results.teardown ?? new BoundarySuccess(),
    } as BoundaryStateHandler,
  })[STATE_NAME];
  if (handler === undefined || typeof handler === 'function') {
    throw new Error('Expected a handler with both setup and teardown');
  }
  return handler;
};

const failure = () =>
  new BoundaryFailure(
    BoundaryFailureKindConstants.CASE_CONFIGURATION_ERROR,
    'the handler broke',
    'the user code',
    'the stack trace',
    'UNDOCUMENTED',
  );

describe('mapStateHandlers', () => {
  it('succeeds when the handlers succeed', async () => {
    const handler = mapHandler({});
    await expect(handler.setup()).resolves.toBeUndefined();
    await expect(handler.teardown()).resolves.toBeUndefined();
  });

  it('fails when the setup handler fails', async () => {
    await expect(mapHandler({ setup: failure() }).setup()).rejects.toThrow(
      'the handler broke',
    );
  });

  it('fails when the teardown handler fails', async () => {
    await expect(
      mapHandler({ teardown: failure() }).teardown(),
    ).rejects.toThrow('the handler broke');
  });
});
