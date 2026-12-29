import { describe, beforeAll, afterAll, it, expect } from 'vitest';
import type * as http from 'node:http';

import start from './__tests__/server/connectors/http/index.js';
import { baseService } from './__tests__/server/domain/baseService.js';
import { userRepo } from './__tests__/server/domain/users/defaultUserRepository.js';
import type { Dependencies } from './__tests__/server/domain/types.js';
import type { User } from './__tests__/server/entities/responses.js';
import { ContractVerifier } from './index.js';
import type { StateHandlers } from './index.js';

// The same as verifyContract's default timeout
const TIMEOUT = 30000;

describe('Server verification but with base config', () => {
  // This test is like the non base one, but with state handlers
  // passed in to the constructor, and the rest of the config per run

  // SERVER SETUP BOILERPLATE
  // REPLACE WITH YOUR OWN SETUP CODE
  let server: http.Server;
  let mockHealthStatus = true;
  let mockHealthEtag: string | undefined;
  let mockGetUser: (id: string) => User | undefined = () => undefined;
  const port = 8097;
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

  // [CORE-STATE-08] state handlers in the base config
  //
  // The verifyContract harness passes the same config to both the
  // ContractVerifier constructor and prepareVerificationTests, so it can't
  // show the difference between base config and per-run config. So this test
  // drives ContractVerifier directly, the way the harness does internally:
  //
  // - the constructor (base) config has the provider name and the state
  //   handlers, and nothing else
  // - the per-run config, given to prepareVerificationTests, has the server's
  //   baseUrlUnderTest and throwOnFail
  //
  // Note that in JS the distinction is made by the DSL, not the core:
  // prepareVerificationTests merges the per-run config over the constructor
  // config before it crosses the boundary (see ContractVerifier in
  // contract-case-dsl-js). This test proves that state handlers given only to
  // the constructor are used, and that per-run config is applied to the run
  // (without the per-run baseUrlUnderTest, every test would fail).
  describe('state handlers in the constructor config', () => {
    const verifier = new ContractVerifier({
      providerName: 'http response provider',
      stateHandlers,
    });

    const contracts = verifier.prepareVerificationTests({
      mockConfig: {
        http: {
          baseUrlUnderTest: `http://localhost:${port}`,
        },
      },
      throwOnFail: true,
    });

    it('[CORE-STATE-08] finds the contract to verify', () => {
      expect(contracts.length).toBeGreaterThan(0);
    });

    contracts.forEach((contract) => {
      describe(`Contract ${contract.contractIndex} between ${contract.description.consumerName} and ${contract.description.providerName}`, () => {
        contract.testHandles.forEach((test) => {
          it(
            `[CORE-STATE-08] ${test.testName}`,
            () => verifier.runPreparedTest(test),
            TIMEOUT,
          );
        });
        it(
          '[CORE-STATE-08] Overall verification result',
          () => verifier.closePreparedVerification(contract.contractIndex),
          TIMEOUT,
        );
      });
    });
  });
});
