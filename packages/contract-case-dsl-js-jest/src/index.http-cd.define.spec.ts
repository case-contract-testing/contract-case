// These imports are our code under test
import api from './__tests__/client/http.js';
import { ApiError } from './__tests__/client/entities/apiErrors.js';
import { UserNotFoundConsumerError } from './__tests__/client/entities/errors.js';

// These imports are from Case
import {
  inState,
  httpStatus,
  namedMatch,
  referenceMatch,
  shapedLike,
  stateVariable,
  stringPrefix,
  willSendHttpRequest,
  HttpRequestConfig,
  defineContract,
  anyString,
  stringSuffix,
  arrayEachEntryMatches,
  basicAuth,
  bearerToken,
  anyBoolean,
  anyNumber,
  encodedStringBase64,
  stringifiedJson,
  uriEncodedString,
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
      // The names of these interactions include the keys of each object. Java's
      // connector always sorts them, so they're in alphabetical order here too.
      // The interactions run in the order of their IDs, so that every language
      // writes the same contract.
      describe('health get', () => {
        const sendHealthRequest = (config: HttpRequestConfig) =>
          api(config.mock.baseUrl).health();
        describe('When the server is up', () => {
          const state = inState('Server is up');

          describe('health endpoint', () => {
            it('[HTTP-CD-01] health check (named request)', () =>
              contract.runInteraction(
                {
                  states: [state],
                  definition: willSendHttpRequest({
                    request: namedMatch('Get health', {
                      method: 'GET',
                      path: '/health',
                      headers: { accept: 'application/json' },
                    }),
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

            // This refers to the request that was named by HTTP-CD-01
            describe('arbitrary status response string', () => {
              it('[HTTP-CD-02] any status (reference to named request)', () =>
                contract.runInteraction(
                  {
                    states: [state],
                    definition: willSendHttpRequest({
                      request: referenceMatch('Get health'),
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

              it('[HTTP-CD-03] not modified (two ordered states)', () =>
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
          });
        });
        describe('When the server is down', () => {
          const state = inState('Server is down');
          describe('No body server response', () => {
            it('[HTTP-CD-04] down, any error status', () =>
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
            it('[HTTP-CD-05] down, specific response', async () =>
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
        describe('Tags', () => {
          describe('when the user exists', () => {
            it('[HTTP-CD-06] array in a response', () =>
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
        describe('With query variables', () => {
          const sendUserRequest = (setup: HttpRequestConfig) =>
            api(setup.mock.baseUrl).getUserByQuery(
              setup.getStateVariable('userId'),
            );
          describe('when the user exists', () => {
            const responseBody = { userId: stateVariable('userId') };

            it('[HTTP-CD-07] user by query: exists', async () =>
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
            it('[HTTP-CD-08] user by query: not found', () =>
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
              name: anyString('john smith'),
              userId: stateVariable('userId'),
            };

            it('[HTTP-CD-09] user by path: exists', async () =>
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
            it('[HTTP-CD-10] user by path: not found', () =>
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
      });
      describe('Health with credentials', () => {
        const state = inState('Server is up');

        describe('with a bearer token', () => {
          it('[HTTP-CD-11] bearer token header', () =>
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

        describe('with a username and password', () => {
          it('[HTTP-CD-12] basic auth header', () =>
            contract.runInteraction(
              {
                states: [state],
                definition: willSendHttpRequest({
                  request: {
                    method: 'GET',
                    path: '/health',
                    headers: {
                      authorization: basicAuth(
                        anyString('user'),
                        anyString('pass'),
                      ),
                    },
                  },
                  response: { status: 200, body: { status: 'up' } },
                }),
              },
              {
                trigger: (config: HttpRequestConfig) =>
                  api(config.mock.baseUrl, {
                    username: 'user',
                    password: 'pass',
                  }).health(),
                testResponse: (health) => {
                  expect(health).toEqual('up');
                },
              },
            ));
        });
      });
      describe('Creating a user', () => {
        const createdUser = {
          active: anyBoolean(true),
          name: anyString('john smith'),
          score: anyNumber(0.5),
          userId: anyString('123'),
        };

        it('[HTTP-CD-13] request with a body', () =>
          contract.runInteraction(
            {
              states: [inState('Server is up')],
              definition: willSendHttpRequest({
                request: {
                  method: 'POST',
                  path: '/users',
                  headers: { 'content-type': 'application/json' },
                  body: { name: anyString('john smith') },
                },
                response: { status: 201, body: createdUser },
              }),
            },
            {
              trigger: (setup: HttpRequestConfig) =>
                api(setup.mock.baseUrl).createUser({ name: 'john smith' }),
              testResponse: (user) => {
                expect(user).toEqual(contract.stripMatchers(createdUser));
              },
            },
          ));

        it('[HTTP-CD-14] encoded values in a body', () =>
          contract.runInteraction(
            {
              states: [inState('Server is up')],
              definition: willSendHttpRequest({
                request: {
                  method: 'POST',
                  path: '/users',
                  body: {
                    avatar: encodedStringBase64(anyString('picture')),
                    name: anyString('john smith'),
                    preferences: stringifiedJson({
                      theme: anyString('dark'),
                    }),
                  },
                },
                response: { status: 201, body: createdUser },
              }),
            },
            {
              trigger: (setup: HttpRequestConfig) =>
                api(setup.mock.baseUrl).createUser({
                  name: 'john smith',
                  avatar: 'picture',
                  preferences: { theme: 'dark' },
                }),
              testResponse: (user) => {
                expect(user).toEqual(contract.stripMatchers(createdUser));
              },
            },
          ));
      });
      describe('With an ID that needs URI encoding', () => {
        it('[HTTP-CD-15] URI-encoded path segment', () =>
          contract.runRejectingInteraction(
            {
              states: [
                inState('Server is up'),
                inState('No users exist', { userId: '123' }),
              ],
              definition: willSendHttpRequest({
                request: {
                  method: 'GET',
                  path: stringPrefix(
                    '/users/',
                    uriEncodedString(anyString('john smith')),
                  ),
                },
                response: { status: 404 },
              }),
            },
            {
              trigger: (setup: HttpRequestConfig) =>
                api(setup.mock.baseUrl).getUserByPath('john smith'),
              testErrorResponse: (e) => {
                expect(e).toBeInstanceOf(UserNotFoundConsumerError);
              },
            },
          ));
      });
    },
    // The harness's callback. CORE-CFG-02 checks this result too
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
