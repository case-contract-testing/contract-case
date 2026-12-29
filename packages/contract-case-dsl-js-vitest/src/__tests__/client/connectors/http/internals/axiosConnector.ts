import axios from 'axios';

import type { Credentials } from '../../../entities/types.js';
import { unmarshallSuccess, unmarshallFailure } from './marshaller.js';

type HttpConnector = {
  authedGet: <T>(path: string, query?: Record<string, string>) => Promise<T>;
  get: <T>(path: string) => Promise<T>;
  getIfNoneMatch: (
    path: string,
    etag: string,
  ) => Promise<'not-modified' | 'modified'>;
  post: <T>(path: string, body: object) => Promise<T>;
};

const authorizationValue = (credentials: Credentials): string =>
  typeof credentials === 'string'
    ? `Bearer ${credentials}`
    : `Basic ${Buffer.from(
        `${credentials.username}:${credentials.password}`,
      ).toString('base64')}`;

// This is the connector for axios.
// It knows how to turn logical requests into axios calls

export const makeAxiosConnector = (
  baseurl: string,
  credentials?: Credentials,
): HttpConnector => {
  // If we were given credentials, send them on every request
  const authHeaders: Record<string, string> =
    credentials !== undefined
      ? { Authorization: authorizationValue(credentials) }
      : {};

  return {
    authedGet: (path, query) =>
      axios
        .get(`${baseurl}${path}`, {
          headers: { Accept: 'application/json', ...authHeaders },
          ...(query ? { params: query } : {}),
        })
        .then(unmarshallSuccess, unmarshallFailure),
    get: (path) =>
      axios
        .get(`${baseurl}${path}`, {
          headers: { Accept: 'application/json', ...authHeaders },
        })
        .then(unmarshallSuccess, unmarshallFailure),
    // A conditional GET. If the server replies 304 Not Modified, the cached copy
    // is still valid; any 2XX means the resource changed.
    getIfNoneMatch: (path, etag) =>
      axios
        .get(`${baseurl}${path}`, {
          headers: {
            Accept: 'application/json',
            'If-None-Match': etag,
            ...authHeaders,
          },
          validateStatus: (status) =>
            status === 304 || (status >= 200 && status < 300),
        })
        .then((response) =>
          response.status === 304 ? 'not-modified' : 'modified',
        ),
    post: (path, body) =>
      axios
        .post(`${baseurl}${path}`, body, {
          headers: {
            Accept: 'application/json',
            'Content-Type': 'application/json',
            ...authHeaders,
          },
        })
        .then(unmarshallSuccess, unmarshallFailure),
  };
};
