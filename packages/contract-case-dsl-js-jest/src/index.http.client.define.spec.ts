// These imports are our code under test
import api from './__tests__/client/http.js';
import { ApiError } from './__tests__/client/entities/apiErrors.js';
import { UserNotFoundConsumerError } from './__tests__/client/entities/errors.js';

// These imports are from Case
import {
  inState,
  httpStatus,
  shapedLike,
  stateVariable,
  stringPrefix,
  willSendHttpRequest,
  HttpRequestConfig,
  defineContract,
  anyString,
  stringSuffix,
  arrayEachEntryMatches,
  bearerToken,
} from './index.js';

const contractDetails = {
  consumerName: 'http response consumer',
  providerName: 'http response provider',
};

describe('e2e http consumer driven', () => {
  defineContract(
    {
      ...contractDetails,
    },
    (contract) => {
      describe('health get', () => {
        const sendHealthRequest = (config: HttpRequestConfig) =>
          api(config.mock.baseUrl).health();
        describe('When the server is up', () => {
          const state = inState('Server is up');

          describe('health endpoint', () => {
            // This is HC-01 without the namedMatch. The spec wraps the whole
            // request in namedMatch('Get health', ...), but the JS DSL's
            // willSendHttpRequest always spreads the request into an http
            // request matcher, which breaks a request that is a namedMatch
            // (the core reports "The provided matcher did not resolve to a
            // string" at request.method). So it stays a literal request.
            it('behaves as expected', () =>
              contract.runInteraction(
                {
                  states: [state],
                  definition: willSendHttpRequest({
                    request: {
                      method: 'GET',
                      path: '/health',
                      headers: { accept: 'application/json' },
                    },
                    response: { status: 200, body: { status: 'up' } },
                  }),
                },
                {
                  trigger: sendHealthRequest,

                  testResponse: (health) => {
                    expect(health).toEqual('up');
                  },
                },
              ));

            // This is like HC-02, but the JS DSL has no referenceMatch (gap
            // G1), so it uses a literal request
            describe('arbitrary status response string', () => {
              it('behaves as expected', () =>
                contract.runInteraction(
                  {
                    states: [state],
                    definition: willSendHttpRequest({
                      request: {
                        method: 'GET',
                        path: '/health',
                      },
                      response: {
                        status: 200,
                        body: shapedLike({ status: 'whatever' }),
                      },
                    }),
                  },
                  {
                    trigger: sendHealthRequest,
                    testResponse: (health) => {
                      expect(health).toEqual('whatever');
                    },
                  },
                ));
            });

            describe('when the health has not changed', () => {
              const sendConditionalHealthRequest = (
                config: HttpRequestConfig,
              ) => api(config.mock.baseUrl).healthIfNoneMatch('"abc123"');

              it('[HC-03] not modified (two ordered states)', () =>
                contract.runInteraction(
                  {
                    states: [state, inState('With an active etag of abc123')],
                    definition: willSendHttpRequest({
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
                  },
                  {
                    trigger: sendConditionalHealthRequest,
                    testResponse: (result) => {
                      expect(result).toEqual('not-modified');
                    },
                  },
                ));
            });

            describe('with a bearer token', () => {
              it('[HC-12] auth header matchers', () =>
                contract.runInteraction(
                  {
                    states: [state],
                    definition: willSendHttpRequest({
                      request: {
                        method: 'GET',
                        path: '/health',
                        headers: {
                          authorization: bearerToken(anyString('token')),
                        },
                      },
                      response: { status: 200, body: { status: 'up' } },
                    }),
                  },
                  {
                    trigger: (config: HttpRequestConfig) =>
                      api(config.mock.baseUrl, 'token').health(),
                    testResponse: (health) => {
                      expect(health).toEqual('up');
                    },
                  },
                ));
            });
          });
        });
        describe('When the server is down', () => {
          const state = inState('Server is down');
          describe('No body server response', () => {
            it('[HC-04] down, any error status', () =>
              contract.runRejectingInteraction(
                {
                  states: [state],
                  definition: willSendHttpRequest({
                    request: {
                      method: 'GET',
                      path: '/health',
                    },
                    response: { status: httpStatus(['4XX', '5XX']) },
                  }),
                },
                {
                  trigger: sendHealthRequest,
                  testErrorResponse: (e) => {
                    expect(e).toBeInstanceOf(ApiError);
                  },
                },
              ));
          });

          describe('specific server response', () => {
            it('[HC-05] down, specific response', async () =>
              contract.runRejectingInteraction(
                {
                  states: [state],
                  definition: willSendHttpRequest({
                    request: {
                      method: 'GET',
                      path: '/health',
                    },
                    response: { status: 503, body: { status: 'down' } },
                  }),
                },
                {
                  trigger: sendHealthRequest,
                  testErrorResponse: (e) => {
                    expect(e).toBeInstanceOf(ApiError);
                  },
                },
              ));
          });
        });
      });
      describe('User', () => {
        describe('With query variables', () => {
          const sendUserRequest = (setup: HttpRequestConfig) =>
            api(setup.mock.baseUrl).getUserByQuery(
              setup.getStateVariable('userId'),
            );
          describe('when the user exists', () => {
            const responseBody = { userId: stateVariable('userId') };

            it('[HC-07] user by query: exists', async () =>
              contract.runInteraction(
                {
                  states: [
                    inState('Server is up'),
                    inState('A user exists', { userId: '123' }),
                  ],
                  definition: willSendHttpRequest({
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
                },
                {
                  trigger: sendUserRequest,
                  testResponse: (user) => {
                    expect(contract.stripMatchers(responseBody)).toEqual({
                      userId: '123',
                    });
                    expect(user).toEqual(contract.stripMatchers(responseBody));
                  },
                },
              ));
          });
          describe("when the user doesn't exist", () => {
            it('[HC-08] user by query: not found', () =>
              contract.runRejectingInteraction(
                {
                  states: [
                    inState('Server is up'),
                    inState('No users exist', { userId: '123' }),
                  ],
                  definition: willSendHttpRequest({
                    request: {
                      method: 'GET',
                      path: '/users',
                      query: { id: stateVariable('userId') },
                    },
                    response: {
                      status: 404,
                    },
                  }),
                },
                {
                  trigger: sendUserRequest,
                  testErrorResponse: (e) => {
                    expect(e).toBeInstanceOf(UserNotFoundConsumerError);
                  },
                },
              ));
          });
        });
        describe('With path variables', () => {
          const sendUserRequest = (setup: HttpRequestConfig) =>
            api(setup.mock.baseUrl).getUserByPath(
              setup.getStateVariable('userId'),
            );
          describe('when the user exists', () => {
            const responseBody = {
              userId: stateVariable('userId'),
              name: anyString('john smith'),
            };

            it('[HC-09] user by path: exists', async () =>
              contract.runInteraction(
                {
                  states: [
                    inState('Server is up'),
                    inState('A user exists', { userId: '123' }),
                  ],
                  definition: willSendHttpRequest({
                    request: {
                      method: 'GET',
                      path: stringPrefix('/users/', stateVariable('userId')),
                    },
                    response: {
                      status: 200,
                      body: responseBody,
                    },
                  }),
                },
                {
                  trigger: sendUserRequest,
                  testResponse: (user) => {
                    expect(contract.stripMatchers(responseBody)).toEqual({
                      name: 'john smith',
                      userId: '123',
                    });
                    expect(user).toEqual(contract.stripMatchers(responseBody));
                  },
                },
              ));
          });
          describe("when the user doesn't exist", () => {
            it('[HC-10] user by path: not found', () =>
              contract.runRejectingInteraction(
                {
                  states: [
                    inState('Server is up'),
                    inState('No users exist', { userId: '123' }),
                  ],
                  definition: willSendHttpRequest({
                    request: {
                      method: 'GET',
                      path: stringPrefix('/users/', stateVariable('userId')),
                    },
                    response: {
                      status: 404,
                    },
                  }),
                },
                {
                  trigger: sendUserRequest,
                  testErrorResponse: (e) => {
                    expect(e).toBeInstanceOf(UserNotFoundConsumerError);
                  },
                },
              ));
          });
        });
        describe('Tags', () => {
          describe('when the user exists', () => {
            it('[HC-06] array in a response', () =>
              contract.runInteraction(
                {
                  states: [
                    inState('Server is up'),
                    inState('A user exists', { userId: '123' }),
                  ],
                  definition: willSendHttpRequest({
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
                },
                {
                  trigger: (setup: HttpRequestConfig) =>
                    api(setup.mock.baseUrl).getUserTags(
                      setup.getStateVariable('userId'),
                    ),
                  testResponse: (tags) => {
                    expect(tags).toEqual(['someTag']);
                  },
                },
              ));
          });
        });
      });
    },
    // [HC-11] contract-written result
    (details) => {
      // It's kind of annoying to test this inside a harness, so we
      // do it here. This just asserts that the details object contains
      // the expected results.

      // eslint-disable-next-line jest/no-standalone-expect
      expect(details.consumerSlug).toBe('http-response-consumer');
      // eslint-disable-next-line jest/no-standalone-expect
      expect(details.providerSlug).toBe('http-response-provider');
      // eslint-disable-next-line jest/no-standalone-expect
      expect(details.contractPaths).toHaveLength(2);
      details.contractPaths.forEach((path) => {
        // eslint-disable-next-line jest/no-standalone-expect
        expect(path.endsWith('.case.json')).toBeTruthy();
      });
    },
  );
});
