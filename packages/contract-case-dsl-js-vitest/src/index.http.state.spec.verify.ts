import { describe, it, expect, beforeAll, afterAll } from 'vitest';

import { startRecordingHealthServer } from './__tests__/fixtures/recordingHealthServer.js';
import type { RecordingHealthServer } from './__tests__/fixtures/recordingHealthServer.js';
import { runTestsMatching } from './__tests__/fixtures/runTestsMatching.js';
import { ContractVerifier } from './index.js';

describe('state handlers around a request, during verification', () => {
  let server: RecordingHealthServer;

  beforeAll(async () => {
    server = await startRecordingHealthServer();
  }, 60000);

  afterAll(() => server.close());

  it('[HTTP-SV-02] calls every setup, then sends the request, then calls every teardown', async () => {
    const verifier = new ContractVerifier({
      consumerName: 'http response consumer',
      providerName: 'http response provider',
      contractDir: './case-contracts',
      publish: 'NEVER',
      printResults: false,
      throwOnFail: true,
      stateHandlers: server.stateHandlers,
      mockConfig: { http: { baseUrlUnderTest: server.baseUrl } },
    });

    // HTTP-CD-03 is the only interaction with this state
    await runTestsMatching(verifier, 'With an active etag of abc123', () => {
      const calls = server.calls.splice(0);
      expect(calls.slice(0, 3)).toEqual([
        'setup:Server is up',
        'setup:With an active etag of abc123',
        'interaction',
      ]);
      // The spec doesn't give an order for the teardowns
      expect(calls.slice(3).sort()).toEqual([
        'teardown:Server is up',
        'teardown:With an active etag of abc123',
      ]);
    });
  });
});
