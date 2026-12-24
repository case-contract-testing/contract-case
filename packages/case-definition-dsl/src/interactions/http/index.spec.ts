import {
  ProduceHttpResponse,
  ConsumeHttpResponse,
  willReceiveHttpRequest,
  willSendHttpRequest,
} from '@contract-case/case-core-plugin-http-dsl';
import { HttpRequest } from '../../matchers/http';

import { WillReceiveHttpRequest, WillSendHttpRequest } from '.';

describe('http mocks', () => {
  describe('will receive http request', () => {
    it('compiles', () => {
      const a: ProduceHttpResponse = new WillReceiveHttpRequest({
        request: new HttpRequest({ path: '/', method: 'get' }),
        response: { status: '200' },
      });
      expect(a).not.toBe(null);
    });
  });

  describe('will send http request', () => {
    it('compiles', () => {
      const a: ConsumeHttpResponse = new WillSendHttpRequest({
        request: new HttpRequest({ path: '/', method: 'get' }),
        response: { status: '200' },
      });
      expect(a).not.toBe(null);
    });
  });

  describe('mock type', () => {
    const example = { request: { path: '/', method: 'get' } };

    it('is the same as the http plugin for WillReceiveHttpRequest', () => {
      const pluginDefinition = willReceiveHttpRequest({
        ...example,
        response: { status: 200 },
      });
      const definition = new WillReceiveHttpRequest({
        request: pluginDefinition.request,
        response: pluginDefinition.response,
      });

      expect(definition.toJSON()).toEqual(pluginDefinition);
    });

    it('is the same as the http plugin for WillSendHttpRequest', () => {
      const pluginDefinition = willSendHttpRequest({
        ...example,
        response: { status: 200 },
      });
      const definition = new WillSendHttpRequest({
        request: pluginDefinition.request,
        response: pluginDefinition.response,
      });

      expect(definition.toJSON()).toEqual(pluginDefinition);
    });
  });
});
