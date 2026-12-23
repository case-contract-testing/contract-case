import { describe, it, expect, beforeAll, afterAll } from 'vitest';

import { startRecordingHealthServer } from './__tests__/fixtures/recordingHealthServer.js';
import type { RecordingHealthServer } from './__tests__/fixtures/recordingHealthServer.js';
import {
  ContractCaseDefiner,
  inState,
  willReceiveHttpRequest,
} from './index.js';

describe('state handlers around a request, during definition', () => {
  let server: RecordingHealthServer;

  beforeAll(async () => {
    server = await startRecordingHealthServer();
  }, 60000);

  afterAll(() => server.close());

  it('[HTTP-SD-17] calls every setup, then sends the request, then calls every teardown', async () => {
    // This never calls endRecord(), so it doesn't write a contract
    const contract = new ContractCaseDefiner({
      consumerName: 'recorded http request consumer',
      providerName: 'recorded http request provider',
      testRunId:
        process.env['VITEST_POOL_ID'] || 'VITEST_POOL_ID_WAS_UNDEFINED',
      publish: 'NEVER',
      printResults: false,
      stateHandlers: server.stateHandlers,
      mockConfig: { http: { baseUrlUnderTest: server.baseUrl } },
    });
    await contract.runInteraction({
      states: [
        inState('Server is up'),
        inState('With an active etag of abc123'),
      ],
      definition: willReceiveHttpRequest({
        request: {
          method: 'GET',
          path: '/health',
          headers: {
            accept: 'application/json',
            'if-none-match': '"abc123"',
          },
        },
        response: { status: 304 },
      }),
    });

    expect(server.calls.slice(0, 3)).toEqual([
      'setup:Server is up',
      'setup:With an active etag of abc123',
      'interaction',
    ]);
    // The spec doesn't give an order for the teardowns
    expect(server.calls.slice(3).sort()).toEqual([
      'teardown:Server is up',
      'teardown:With an active etag of abc123',
    ]);
  });
});
