import { describe, beforeAll, afterAll } from 'vitest';
import type * as http from 'node:http';

import start from './__tests__/server/connectors/http/index.js';
import { baseService } from './__tests__/server/domain/baseService.js';
import { userRepo } from './__tests__/server/domain/users/defaultUserRepository.js';
import type { Dependencies } from './__tests__/server/domain/types.js';
import type { User } from './__tests__/server/entities/responses.js';
import { verifyContract } from './boundaries/vitest/vitest.js';
import type { StateHandlers } from './index.js';

// [HTTP-SV-01] state handlers against a real server
describe('Server verification', () => {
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
