import { describe, it, beforeAll, afterAll } from 'vitest';

// These imports are our code under test
import type * as http from 'node:http';
import * as fs from 'node:fs';
import * as os from 'node:os';
import * as path from 'node:path';
import start from './__tests__/server/http.js';
import type { User } from './__tests__/server/entities/responses.js';
import type { Dependencies } from './__tests__/server/domain/types.js';
import { baseService } from './__tests__/server/domain/baseService.js';

import {
  inState,
  httpStatus,
  shapedLike,
  stateVariable,
  stringPrefix,
  StateHandlers,
  willReceiveHttpRequest,
  defineContract,
  anyString,
  arrayEachEntryMatches,
  bearerToken,
  stringSuffix,
} from './index.js';

describe('e2e http provider driven', () => {
  describe('test and write contract', () => {
    // CODE UNDER TEST SETUP BOILERPLATE
    let server: http.Server;
    let mockHealthStatus = true;
    let mockHealthEtag: string | undefined;
    let mockGetUser: (id: string) => User | undefined = () => undefined;
    const port = 8095;
    const serverDependencies: Dependencies = {
      healthService: {
        ready: () => mockHealthStatus,
        etag: () => mockHealthEtag,
      },
      baseService,
      userRepository: { get: (id) => mockGetUser(id) },
    };

    beforeAll(async () => {
      server = await start(port, serverDependencies);
    });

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
    // END CODE UNDER TEST SETUP BOILERPLATE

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
          // Make a user ID
          const userId = '42';
          // Mock the repository layer call
          // so that it returns a User object if called
          // with the ID above
          mockGetUser = (id) => {
            if (id === userId)
              return {
                userId,
                name: 'John',
              };
            return undefined;
          };
          // Return the userId as a state variable
          return { userId };
        },
        teardown: () => {
          // Remove the mock, so that the server state
          // was the same as it was before the test
          mockGetUser = () => undefined;
        },
      },
      'No users exist': () => {
        // Mock the repository layer call
        // so that it always returns nothing
        mockGetUser = () => undefined;
        // We still need to return a userId, since some tests expect
        // state variable to return it
        return { userId: '345' };
      },
    };

    defineContract(
      {
        consumerName: 'http request consumer',
        providerName: 'http request provider',
        stateHandlers,
        mockConfig: {
          http: {
            // Replace this with your own server URL
            baseUrlUnderTest: `http://localhost:${port}`,
          },
        },
      },
      (contract) => {
        describe('health get', () => {
          describe('When the server is up', () => {
            const state = inState('Server is up');

            describe('health endpoint', () => {
              it('[HS-01] health check', () =>
                contract.runInteraction({
                  states: [state],
                  definition: willReceiveHttpRequest({
                    request: {
                      method: 'GET',
                      path: '/health',
                      headers: { accept: 'application/json' },
                    },
                    response: { status: 200, body: { status: 'up' } },
                  }),
                }));

              describe('arbitrary status response string', () => {
                it('behaves as expected', () =>
                  contract.runInteraction({
                    states: [state],
                    definition: willReceiveHttpRequest({
                      request: {
                        method: 'GET',
                        path: '/health',
                      },
                      response: {
                        status: 200,
                        body: shapedLike({ status: 'whatever' }),
                      },
                    }),
                  }));
              });

              describe('when the health has not changed', () => {
                it('[HS-03] not modified (two ordered states)', () =>
                  contract.runInteraction({
                    states: [state, inState('With an active etag of abc123')],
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
                  }));
              });

              describe('with a bearer token', () => {
                it('[HS-12] auth header matchers', () =>
                  contract.runInteraction({
                    states: [state],
                    definition: willReceiveHttpRequest({
                      request: {
                        method: 'GET',
                        path: '/health',
                        headers: {
                          authorization: bearerToken(anyString('token')),
                        },
                      },
                      response: { status: 200, body: { status: 'up' } },
                    }),
                  }));
              });
            });
          });
          describe('When the server is down', () => {
            const state = inState('Server is down');
            describe('No body server response', () => {
              it('[HS-04] down, any error status', () =>
                contract.runRejectingInteraction({
                  states: [state],
                  definition: willReceiveHttpRequest({
                    request: {
                      method: 'GET',
                      path: '/health',
                    },
                    response: { status: httpStatus(['4XX', '5XX']) },
                  }),
                }));
            });

            describe('specific server response', () => {
              it('[HS-05] down, specific response', async () =>
                contract.runRejectingInteraction({
                  states: [state],
                  definition: willReceiveHttpRequest({
                    request: {
                      method: 'GET',
                      path: '/health',
                    },
                    response: { status: 503, body: { status: 'down' } },
                  }),
                }));
            });
          });
        });
        describe('User', () => {
          describe('With query variables', () => {
            describe('when the user exists', () => {
              const responseBody = { userId: stateVariable('userId') };

              it('[HS-07] user by query: exists', async () =>
                contract.runInteraction({
                  states: [
                    inState('Server is up'),
                    inState('A user exists', { userId: '123' }),
                  ],
                  definition: willReceiveHttpRequest({
                    request: {
                      method: 'GET',
                      path: '/users',
                      query: { id: stateVariable('userId') },
                    },
                    response: {
                      status: 200,
                      body: responseBody,
                    },
                  }),
                }));
            });
            describe("when the user doesn't exist", () => {
              it('[HS-08] user by query: not found', () =>
                contract.runRejectingInteraction({
                  states: [
                    inState('Server is up'),
                    inState('No users exist', { userId: '123' }),
                  ],
                  definition: willReceiveHttpRequest({
                    request: {
                      method: 'GET',
                      path: '/users',
                      query: { id: stateVariable('userId') },
                    },
                    response: {
                      status: 404,
                    },
                  }),
                }));
            });
          });
          describe('with path variables', () => {
            describe('when the user exists', () => {
              const responseBody = { userId: stateVariable('userId') };

              it('[HS-09] user by path: exists', async () =>
                contract.runInteraction({
                  states: [
                    inState('Server is up'),
                    inState('A user exists', { userId: '123' }),
                  ],
                  definition: willReceiveHttpRequest({
                    request: {
                      method: 'GET',
                      path: stringPrefix('/users/', stateVariable('userId')),
                    },
                    response: {
                      status: 200,
                      body: responseBody,
                    },
                  }),
                }));
            });
            describe("when the user doesn't exist", () => {
              it('[HS-10] user by path: not found', () =>
                contract.runRejectingInteraction({
                  states: [
                    inState('Server is up'),
                    inState('No users exist', { userId: '123' }),
                  ],
                  definition: willReceiveHttpRequest({
                    request: {
                      method: 'GET',
                      path: stringPrefix('/users/', '123'),
                    },
                    response: {
                      status: 404,
                    },
                  }),
                }));
            });
          });
          describe('tags', () => {
            describe('when the user exists', () => {
              it('[HS-06] array in a response', () =>
                contract.runInteraction({
                  states: [
                    inState('Server is up'),
                    inState('A user exists', { userId: '123' }),
                  ],
                  definition: willReceiveHttpRequest({
                    request: {
                      method: 'GET',
                      path: stringPrefix(
                        '/users/',
                        stringSuffix(stateVariable('userId'), '/tags'),
                      ),
                    },
                    response: {
                      status: 200,
                      body: {
                        tags: arrayEachEntryMatches(anyString('someTag')),
                      },
                    },
                  }),
                }));
            });
          });
        });
      },
    );

    // The configuration tests below write their contracts to a temporary
    // directory, so that they don't change the committed HS contract. The
    // contracts there are always new, so they need OVERWRITE
    const configContractDir = fs.mkdtempSync(
      path.join(os.tmpdir(), 'case-http-server-config-'),
    );

    afterAll(() => {
      fs.rmSync(configContractDir, { recursive: true, force: true });
    });

    describe('[CFG-13] top-level baseUrlUnderTest', () => {
      defineContract(
        {
          consumerName: 'http request consumer',
          providerName: 'http request provider',
          contractDir: path.join(configContractDir, 'cfg-13'),
          changedContracts: 'OVERWRITE',
          stateHandlers,
          // This is the deprecated top-level setting, instead of
          // mockConfig.http.baseUrlUnderTest
          baseUrlUnderTest: `http://localhost:${port}`,
        },
        (contract) => {
          it('[CFG-13] health check with a top-level baseUrlUnderTest', () =>
            contract.runInteraction({
              states: [inState('Server is up')],
              definition: willReceiveHttpRequest({
                request: {
                  method: 'GET',
                  path: '/health',
                  headers: { accept: 'application/json' },
                },
                response: { status: 200, body: { status: 'up' } },
              }),
            }));
        },
      );
    });

    describe('[CFG-14] per-interaction config override', () => {
      // Nothing listens on this port. If the per-interaction mockConfig below
      // didn't take effect, the request would go here, and the interaction
      // would fail because the connection is refused.
      const unusedPort = 8101;

      defineContract(
        {
          consumerName: 'http request consumer',
          providerName: 'http request provider',
          contractDir: path.join(configContractDir, 'cfg-14'),
          changedContracts: 'OVERWRITE',
          stateHandlers,
          mockConfig: {
            http: { baseUrlUnderTest: `http://localhost:${unusedPort}` },
          },
        },
        (contract) => {
          // The spec bases this case on HC-01. In JS, though, the HTTP mock
          // server (willSendHttpRequest) reads nothing from mockConfig, and a
          // per-interaction providerName only reaches the interaction's run
          // context (the contract is still written under the suite's names).
          // So neither override would be observable there. Instead, this
          // overrides mockConfig for the HTTP client mock (willReceiveHttpRequest),
          // where the override decides which server is called.
          it('[CFG-14] health check with mockConfig overridden for the interaction', () =>
            contract.runInteraction(
              {
                states: [inState('Server is up')],
                definition: willReceiveHttpRequest({
                  request: {
                    method: 'GET',
                    path: '/health',
                    headers: { accept: 'application/json' },
                  },
                  response: { status: 200, body: { status: 'up' } },
                }),
              },
              {
                mockConfig: {
                  http: { baseUrlUnderTest: `http://localhost:${port}` },
                },
              },
            ));
        },
      );
    });
  });
});
