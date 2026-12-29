import { describe, it, expect, beforeAll, afterAll } from 'vitest';
import type * as http from 'node:http';

import { startRecordingHealthServer } from './__tests__/fixtures/recordingHealthServer.js';
import type { RecordingHealthServer } from './__tests__/fixtures/recordingHealthServer.js';
import { runVerification } from './__tests__/fixtures/runVerification.js';
import start from './__tests__/server/connectors/http/index.js';
import { baseService } from './__tests__/server/domain/baseService.js';
import { userRepo } from './__tests__/server/domain/users/defaultUserRepository.js';
import type { Dependencies } from './__tests__/server/domain/types.js';
import type { User } from './__tests__/server/entities/responses.js';
import { verifyContract } from './boundaries/vitest/vitest.js';
import { ContractVerifier } from './index.js';
import type { StateHandlers } from './index.js';

// verifyContract makes a test for each interaction in the contract
describe('[HTTP-SV-01] verification against a real server', () => {
  // SERVER SETUP BOILERPLATE
  // REPLACE WITH YOUR OWN SETUP CODE
  let server: http.Server;
  let mockHealthStatus = true;
  let mockHealthEtag: string | undefined;
  let mockGetUser: (id: string) => User | undefined = () => undefined;
  const port = 8096;
  const serverDependencies: Dependencies = {
    healthService: {
      ready: () => mockHealthStatus,
      etag: () => mockHealthEtag,
    },
    baseService,
    userRepository: { ...userRepo, get: (id) => mockGetUser(id) },
  };
  // END SERVER SETUP

  beforeAll(
    async () => {
      server = await start(port, serverDependencies);
    },
    // Long timeout to reduce brittleness in windows tests in github
    60000,
  );
  afterAll(
    () =>
      new Promise<void>((resolve, reject) => {
        if (server) {
          server.close((err?: Error) => {
            if (err) reject(err);
            resolve();
          });
        } else {
          resolve();
        }
      }),
  );
  // END SERVER SETUP BOILERPLATE

  const stateHandlers: StateHandlers = {
    'Server is up': () => {
      mockHealthStatus = true;
    },
    'Server is down': () => {
      mockHealthStatus = false;
    },
    'With an active etag of abc123': {
      setup: () => {
        mockHealthEtag = '"abc123"';
      },
      teardown: () => {
        mockHealthEtag = undefined;
      },
    },
    'A user exists': {
      setup: () => {
        const userId = '42';
        mockGetUser = (id) => {
          if (id === userId)
            return {
              userId,
              name: 'John',
              tags: ['admin'],
            };
          return undefined;
        };
        return { userId };
      },
      teardown: () => {
        mockGetUser = () => undefined;
      },
    },
    'No users exist': () => {
      mockGetUser = () => undefined;
      return { userId: '12' };
    },
  };

  verifyContract({
    providerName: 'http response provider',
    mockConfig: {
      http: {
        baseUrlUnderTest: `http://localhost:${port}`,
      },
    },
    stateHandlers,
  });
});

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
      // index.fix.define.spec.ts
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
