import { UserNotFoundConsumerError } from '../../entities/errors.js';
import { API_NOT_FOUND } from '../../entities/apiErrors.js';
import { makeAxiosConnector } from './internals/axiosConnector.js';
import type { Credentials, ServerHealth } from '../../entities/types.js';

// This is the main API interface. It knows how to turn your business domain
// requests into logical requests for the connector. The connector's job is to
// turn the logical requests into actual requests.

interface User {
  userId: string;
  name: string;
  active?: boolean;
  score?: number;
}

interface NewUser {
  name: string;
  avatar?: string;
  preferences?: Record<string, string>;
}

interface Api {
  getAllProducts: () => Promise<Array<string>>;
  getProduct: (id: string) => Promise<string>;
  getUserByPath: (id: string) => Promise<User>;
  getUserByQuery: (id: string) => Promise<User>;
  getUserTags: (id: string) => Promise<Array<string>>;
  createUser: (user: NewUser) => Promise<User>;
  health: () => Promise<ServerHealth>;
  healthIfNoneMatch: (etag: string) => Promise<'not-modified' | 'modified'>;
}

type WireServerHealth = {
  status: ServerHealth;
};

type WireUserTags = {
  tags: Array<string>;
};

type WireNewUser = {
  name: string;
  /** base64 encoded */
  avatar?: string;
  /** A JSON string */
  preferences?: string;
};

const toWireNewUser = ({
  name,
  avatar,
  preferences,
}: NewUser): WireNewUser => ({
  name,
  ...(avatar !== undefined
    ? { avatar: Buffer.from(avatar).toString('base64') }
    : {}),
  ...(preferences !== undefined
    ? { preferences: JSON.stringify(preferences) }
    : {}),
});

const userNotFound = (id: string) => (e: Error & { code?: string }) => {
  if (e.code === API_NOT_FOUND) {
    throw new UserNotFoundConsumerError(`Unable to find user '${id}'`);
  }
  throw e;
};

// If `credentials` are given, every request sends them in the authorization
// header. A string is a bearer token, and a username and password use basic auth
export const api = (baseurl: string, credentials?: Credentials): Api => {
  const server = makeAxiosConnector(baseurl, credentials);

  return {
    getAllProducts: () => server.authedGet<string[]>('/products'),
    getProduct: (id) => server.authedGet(`/products/${id}`),
    getUserByPath: (id: string) =>
      server
        .authedGet<User>(`/users/${encodeURIComponent(id)}`)
        .catch(userNotFound(id)),
    getUserByQuery: (id: string) =>
      server.authedGet<User>(`/users`, { id }).catch(userNotFound(id)),
    getUserTags: (id: string) =>
      server
        .authedGet<WireUserTags>(`/users/${encodeURIComponent(id)}/tags`)
        .then(({ tags }) => tags)
        .catch(userNotFound(id)),
    createUser: (user) => server.post<User>('/users', toWireNewUser(user)),
    health: () =>
      server.get<WireServerHealth>('/health').then(({ status }) => status),
    healthIfNoneMatch: (etag) => server.getIfNoneMatch('/health', etag),
  };
};

export default api;
