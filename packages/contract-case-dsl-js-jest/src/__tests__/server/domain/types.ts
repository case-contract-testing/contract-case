import type { HelloResponse, NewUser, User } from '../entities/responses.js';

export type BaseService = (ip: string) => HelloResponse;
export type HealthService = {
  ready: () => boolean;
  // The current ETag of the health resource, or undefined if it has no active
  // ETag. Used to answer conditional (If-None-Match) requests.
  etag: () => string | undefined;
};
export type UserService = {
  getUser: (id: string) => User;
  getUserTags: (id: string) => Array<string>;
  createUser: (user: NewUser) => User;
};

export type UserRepository = {
  get: (id: string) => User | undefined;
  // Stores a new user, and returns it with the fields that the server sets
  create: (user: NewUser) => User;
};

export type BaseServiceDependencies = { baseService: BaseService };
export type UserServiceDependencies = { userRepository: UserRepository };
export type HealthServiceDependencies = { healthService: HealthService };

export type Dependencies = BaseServiceDependencies &
  HealthServiceDependencies &
  UserServiceDependencies;
