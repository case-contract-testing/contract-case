import { describe, expect } from 'vitest';

import api from './__tests__/client/http.js';
import { UserNotFoundConsumerError } from './__tests__/client/entities/errors.js';
import { ApiError } from './__tests__/client/entities/apiErrors.js';

import { verifyContract, TriggerGroupMap } from './index.js';
import type { HttpRequestConfig } from './index.js';

// The only thing that the contract says about these fields is their type
const anyCreatedUser = {
  userId: expect.any(String),
  name: expect.any(String),
  active: expect.any(Boolean),
  score: expect.any(Number),
};

// There's a trigger group for
// every request description in this package's HTTP server contract.
const verifierConfig = {
  providerName: 'http request provider',

  triggers: new TriggerGroupMap()
    .addTriggerGroup('an http "GET" request to "/health" without a body', {
      trigger: (setup: HttpRequestConfig) => api(setup.mock.baseUrl).health(),
      testResponses: {
        'returns a (200) response with body an object shaped like {status: <any string>}':
          (health) => expect(typeof health).toBe('string'),
        'a (200) response with body an object shaped like {status: <any string>}':
          (health) => expect(typeof health).toBe('string'),
      },
      testErrorResponses: {
        'returns a (httpStatus 4XX | 5XX) response without a body': (e) => {
          expect(e).toBeInstanceOf(ApiError);
        },
        'returns a (503) response with body an object shaped like {status: "down"}':
          (e) => {
            expect(e).toBeInstanceOf(ApiError);
          },
        'a (httpStatus 4XX | 5XX) response without a body': (e) => {
          expect(e).toBeInstanceOf(ApiError);
        },
        'a (503) response with body an object shaped like {status: "down"}': (
          e,
        ) => {
          expect(e).toBeInstanceOf(ApiError);
        },
      },
    })
    .addTriggerGroup(
      'an http "GET" request to "/health" with the following headers an object shaped like {accept: "application/json"} without a body',
      {
        trigger: (config: HttpRequestConfig) =>
          api(config.mock.baseUrl).health(),
        testResponses: {
          'returns a (200) response with body an object shaped like {status: "up"}':
            (health) => {
              expect(health).toEqual('up');
            },
          'a (200) response with body an object shaped like {status: "up"}': (
            health,
          ) => {
            expect(health).toEqual('up');
          },
        },
      },
    )
    .addTriggerGroup(
      'an http "GET" request to "/health" with the following headers an object shaped like {accept: "application/json",if-none-match: ""abc123""} without a body',
      {
        trigger: (config: HttpRequestConfig) =>
          api(config.mock.baseUrl).healthIfNoneMatch('"abc123"'),
        testResponses: {
          'returns a (304) response without a body': (result) => {
            expect(result).toEqual('not-modified');
          },
          'a (304) response without a body': (result) => {
            expect(result).toEqual('not-modified');
          },
        },
      },
    )
    .addTriggerGroup(
      'an http "GET" request to "/health" with the following headers an object shaped like {authorization: "Bearer <any string>"} without a body',
      {
        trigger: (config: HttpRequestConfig) =>
          api(config.mock.baseUrl, 'some-token').health(),
        testResponses: {
          'returns a (200) response with body an object shaped like {status: "up"}':
            (health) => {
              expect(health).toEqual('up');
            },
          'a (200) response with body an object shaped like {status: "up"}': (
            health,
          ) => {
            expect(health).toEqual('up');
          },
        },
      },
    )
    .addTriggerGroup(
      'an http "GET" request to "/health" with the following headers an object shaped like {authorization: "Basic http basic auth with username=\'<any string>\' and password=<any string>"} without a body',
      {
        trigger: (config: HttpRequestConfig) =>
          api(config.mock.baseUrl, {
            username: 'some-user',
            password: 'some-password',
          }).health(),
        testResponses: {
          'returns a (200) response with body an object shaped like {status: "up"}':
            (health) => {
              expect(health).toEqual('up');
            },
          'a (200) response with body an object shaped like {status: "up"}': (
            health,
          ) => {
            expect(health).toEqual('up');
          },
        },
      },
    )
    .addTriggerGroup(
      'an http "POST" request to "/users" with the following headers an object shaped like {content-type: "application/json"} and body an object shaped like {name: <any string>}',
      {
        trigger: (config: HttpRequestConfig) =>
          api(config.mock.baseUrl).createUser({ name: 'Jane' }),
        testResponses: {
          'returns a (201) response with body an object shaped like {active: <any boolean>,name: <any string>,score: <any number>,userId: <any string>}':
            (user) => {
              expect(user).toEqual(anyCreatedUser);
            },
          'a (201) response with body an object shaped like {active: <any boolean>,name: <any string>,score: <any number>,userId: <any string>}':
            (user) => {
              expect(user).toEqual(anyCreatedUser);
            },
        },
      },
    )
    .addTriggerGroup(
      'an http "POST" request to "/users" and body an object shaped like {avatar: base64 encoded string \'<any string>\',name: <any string>,preferences: json stringified \'an object shaped like {theme: <any string>}\'}',
      {
        trigger: (config: HttpRequestConfig) =>
          api(config.mock.baseUrl).createUser({
            name: 'Jane',
            avatar: 'a different picture',
            preferences: { theme: 'light' },
          }),
        testResponses: {
          'returns a (201) response with body an object shaped like {active: <any boolean>,name: <any string>,score: <any number>,userId: <any string>}':
            (user) => {
              expect(user).toEqual(anyCreatedUser);
            },
          'a (201) response with body an object shaped like {active: <any boolean>,name: <any string>,score: <any number>,userId: <any string>}':
            (user) => {
              expect(user).toEqual(anyCreatedUser);
            },
        },
      },
    )
    .addTriggerGroup(
      'an http "GET" request to "/users/uriEncoded string \'<any string>\'" without a body',
      {
        trigger: (config: HttpRequestConfig) =>
          api(config.mock.baseUrl).getUserByPath('jane & john'),
        testErrorResponses: {
          'returns a (404) response without a body': (e) => {
            expect(e).toBeInstanceOf(UserNotFoundConsumerError);
          },
          'a (404) response without a body': (e) => {
            expect(e).toBeInstanceOf(UserNotFoundConsumerError);
          },
        },
      },
    )
    .addTriggerGroup(
      'an http "GET" request to "/users/{{userId}}/tags" without a body',
      {
        trigger: (setup: HttpRequestConfig) =>
          api(setup.mock.baseUrl).getUserTags(setup.getStateVariable('userId')),
        testResponses: {
          'returns a (200) response with body an object shaped like {tags: an array where each entry matches <any string>}':
            (tags) => {
              expect(tags).toEqual(expect.any(Array));
              expect(tags.length).toBeGreaterThan(0);
              tags.forEach((tag) => expect(typeof tag).toBe('string'));
            },
          'a (200) response with body an object shaped like {tags: an array where each entry matches <any string>}':
            (tags) => {
              expect(tags).toEqual(expect.any(Array));
              expect(tags.length).toBeGreaterThan(0);
              tags.forEach((tag) => expect(typeof tag).toBe('string'));
            },
        },
      },
    )
    .addTriggerGroup(
      'an http "GET" request to "/users"?id={{userId}} without a body',
      {
        trigger: (setup: HttpRequestConfig) =>
          api(setup.mock.baseUrl).getUserByQuery(
            setup.getStateVariable('userId'),
          ),
        testResponses: {
          'returns a (200) response with body an object shaped like {userId: {{userId}}}':
            (user, setup) => {
              expect(user).toEqual({
                userId: setup.getStateVariable('userId'),
              });
            },
          'a (200) response with body an object shaped like {userId: {{userId}}}':
            (user, setup) => {
              expect(user).toEqual({
                userId: setup.getStateVariable('userId'),
              });
            },
        },
        testErrorResponses: {
          'returns a (404) response without a body': (e) => {
            expect(e).toBeInstanceOf(UserNotFoundConsumerError);
          },
          'a (404) response without a body': (e) => {
            expect(e).toBeInstanceOf(UserNotFoundConsumerError);
          },
        },
      },
    )
    .addTriggerGroup('an http "GET" request to "/users/123" without a body', {
      trigger: (config: HttpRequestConfig) =>
        api(config.mock.baseUrl).getUserByPath('123'),
      testErrorResponses: {
        'returns a (404) response without a body': (e) => {
          expect(e).toBeInstanceOf(UserNotFoundConsumerError);
        },
        'a (404) response without a body': (e) => {
          expect(e).toBeInstanceOf(UserNotFoundConsumerError);
        },
      },
    })
    .addTriggerGroup(
      'an http "GET" request to "/users/{{userId}}" without a body',
      {
        trigger: (setup: HttpRequestConfig) =>
          api(setup.mock.baseUrl).getUserByPath(
            setup.getStateVariable('userId'),
          ),
        testResponses: {
          'returns a (200) response with body an object shaped like {userId: {{userId}}}':
            (user, setup) => {
              expect(user).toEqual({
                userId: setup.getStateVariable('userId'),
              });
            },
          'a (200) response with body an object shaped like {userId: {{userId}}}':
            (user, setup) => {
              expect(user).toEqual({
                userId: setup.getStateVariable('userId'),
              });
            },
        },
        testErrorResponses: {
          'returns a (404) response without a body': (e) => {
            expect(e).toBeInstanceOf(UserNotFoundConsumerError);
          },
          'a (404) response without a body': (e) => {
            expect(e).toBeInstanceOf(UserNotFoundConsumerError);
          },
        },
      },
    ),
};

describe('[HTTP-CV-01] trigger groups for HTTP contracts', () => {
  verifyContract(verifierConfig);
});
