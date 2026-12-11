import { UserNotFoundConsumerError } from '../../entities/errors.js';
import { API_NOT_FOUND } from '../../entities/apiErrors.js';
import { makeAxiosConnector } from './internals/axiosConnector.js';
import type { ServerHealth } from '../../entities/types.js';

// This is the main API interface. It knows how to turn your business domain
// requests into logical requests for the connector. The connector's job is to
// turn the logical requests into actual requests.

interface User {
  userId: string;
  name: string;
}

interface Api {
  getAllProducts: () => Promise<Array<string>>;
  getProduct: (id: string) => Promise<string>;
  getUserByPath: (id: string) => Promise<User>;
  getUserByQuery: (id: string) => Promise<User>;
  getUserTags: (id: string) => Promise<Array<string>>;
  health: () => Promise<ServerHealth>;
  healthIfNoneMatch: (etag: string) => Promise<'not-modified' | 'modified'>;
}

type WireServerHealth = {
  status: ServerHealth;
};

type WireUserTags = {
  tags: Array<string>;
};

const userNotFound = (id: string) => (e: Error & { code?: string }) => {
  if (e.code === API_NOT_FOUND) {
    throw new UserNotFoundConsumerError(`Unable to find user '${id}'`);
  }
  throw e;
};

// If `authToken` is given, every request sends it as a bearer token
export const api = (baseurl: string, authToken?: string): Api => {
  const server = makeAxiosConnector(baseurl, authToken);

  return {
    getAllProducts: () => server.authedGet<string[]>('/products'),
    getProduct: (id) => server.authedGet(`/products/${id}`),
    getUserByPath: (id: string) =>
      server.authedGet<User>(`/users/${id}`).catch(userNotFound(id)),
    getUserByQuery: (id: string) =>
      server.authedGet<User>(`/users`, { id }).catch(userNotFound(id)),
    getUserTags: (id: string) =>
      server
        .authedGet<WireUserTags>(`/users/${id}/tags`)
        .then(({ tags }) => tags)
        .catch(userNotFound(id)),
    health: () =>
      server.get<WireServerHealth>('/health').then(({ status }) => status),
    healthIfNoneMatch: (etag) => server.getIfNoneMatch('/health', etag),
  };
};

export default api;
