import { describe, it, expect, beforeAll, afterAll } from 'vitest';

import { startRecordingHealthServer } from './__tests__/fixtures/recordingHealthServer.js';
import type { RecordingHealthServer } from './__tests__/fixtures/recordingHealthServer.js';
import { runVerification } from './__tests__/fixtures/runVerification.js';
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
      // This contract has only the HTTP-CD-03 interaction. It's written by
      // index.verifier.fixture.define.spec.ts
      contractDir: './single-case-contracts/HTTP-SV-02',
      publish: 'NEVER',
      printResults: false,
      throwOnFail: true,
      stateHandlers: server.stateHandlers,
      mockConfig: { http: { baseUrlUnderTest: server.baseUrl } },
    });

    await expect(runVerification(verifier)).resolves.toMatchObject([
      { compatibility: 'COMPATIBLE' },
    ]);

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
