import { describe, it, expect } from 'vitest';
import { interactions, matchers } from '@contract-case/case-definition-dsl';

import {
  changeLogLevel,
  functionArguments,
  functionNamedArguments,
  functionReturnValue,
  functionThrownError,
  logLevel,
  namedMatch,
  referenceMatch,
  willReceiveFunctionCall,
  willReceiveHttpRequest,
  willSendHttpRequest,
} from './index.js';

const toJson = (value: unknown): unknown => JSON.parse(JSON.stringify(value));

const { HttpRequest, HttpResponse } = matchers.http;
const { NamedMatch, ReferenceMatch } = matchers.convenience;

const request = { method: 'GET', path: '/health' };
const response = { status: 200 };

/**
 * These are specific to the JS wrappers, because they're about the way that JS
 * turns object literals into matchers. The spec cases cover how the core
 * behaves with them.
 */
describe('JS DSL declarations', () => {
  describe('named and reference matches for http requests and responses', () => {
    [
      {
        name: 'willSendHttpRequest',
        make: willSendHttpRequest,
        Expected: interactions.http.WillSendHttpRequest,
      },
      {
        name: 'willReceiveHttpRequest',
        make: willReceiveHttpRequest,
        Expected: interactions.http.WillReceiveHttpRequest,
      },
    ].forEach(({ name, make, Expected }) => {
      it(`${name} maps the content of a namedMatch`, () => {
        expect(
          toJson(
            make({
              request: namedMatch('some request', request),
              response: namedMatch('some response', response),
            }),
          ),
        ).toEqual(
          toJson(
            new Expected({
              request: new NamedMatch('some request', new HttpRequest(request)),
              response: new NamedMatch(
                'some response',
                new HttpResponse(response),
              ),
            }),
          ),
        );
      });

      it(`${name} leaves a referenceMatch as it is`, () => {
        expect(
          toJson(
            make({
              request: referenceMatch('some request'),
              response: referenceMatch('some response'),
            }),
          ),
        ).toEqual(
          toJson(
            new Expected({
              request: new ReferenceMatch('some request'),
              response: new ReferenceMatch('some response'),
            }),
          ),
        );
      });

      it(`${name} maps object literals`, () => {
        expect(toJson(make({ request, response }))).toEqual(
          toJson(
            new Expected({
              request: new HttpRequest(request),
              response: new HttpResponse(response),
            }),
          ),
        );
      });
    });
  });

  describe('function matchers', () => {
    it('match the ones that the function interactions make', () => {
      const unnamed = willReceiveFunctionCall({
        functionName: 'some function',
        arguments: ['example', 2],
        returnValue: 'example2',
      });
      expect(functionArguments(['example', 2])).toEqual(unnamed.request);
      expect(functionReturnValue('example2')).toEqual(unnamed.response);
    });

    it('match the ones that the function interactions make, with names', () => {
      const named = willReceiveFunctionCall({
        functionName: 'some function',
        invocationName: 'some invocation',
        arguments: ['example', 2],
        returnValue: 'example2',
        responseName: 'some response',
      });
      expect(functionNamedArguments('some invocation', ['example', 2])).toEqual(
        named.request,
      );
      expect(functionReturnValue('example2', 'some response')).toEqual(
        named.response,
      );
    });

    it('describe a thrown error', () => {
      expect(
        functionThrownError({
          errorClassName: 'CustomError',
          message: 'Oh no',
          errorInternals: { code: 123 },
          responseName: 'some error',
        }),
      ).toEqual({
        '_case:matcher:type': '_case:FunctionResultMatcher',
        '_case:matcher:uniqueName': 'some error',
        errorClassName: 'CustomError',
        message: 'Oh no',
        errorInternals: { code: 123 },
      });
    });
  });

  describe('changeLogLevel', () => {
    it('makes the same matcher as the canonical ChangeLogLevel', () => {
      expect(toJson(changeLogLevel('debug', 'example'))).toEqual(
        toJson(new matchers.convenience.ChangeLogLevel('debug', 'example')),
      );
    });

    it('is still available with its old name', () => {
      expect(logLevel('debug', 'example')).toEqual(
        changeLogLevel('debug', 'example'),
      );
    });
  });
});
