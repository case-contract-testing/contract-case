import type { RequestHandler, Response, Request } from 'express';
import responder from './responder.js';
import {
  BaseServiceDependencies,
  HealthServiceDependencies,
  UserServiceDependencies,
} from '../../domain/types.js';
import { makeUserService } from '../../domain/userService.js';
import { NewUser, User, UserTagsResponse } from '../../entities/responses.js';

export const base: (deps: BaseServiceDependencies) => RequestHandler =
  ({ baseService }: BaseServiceDependencies) =>
  (req: Request, res: Response) => {
    responder(res).success(
      baseService(typeof req.ip === 'string' ? req.ip : 'no clear ip'),
    );
  };

type HealthStatus = 'up' | 'down' | 'starting';

type HealthResponse = { status: HealthStatus };

export const health: (deps: HealthServiceDependencies) => RequestHandler =
  ({ healthService }: HealthServiceDependencies) =>
  (req: Request, res: Response) => {
    // The health endpoint doesn't need authorisation, but if the client sends
    // credentials, they must be a bearer token or basic auth
    const { authorization } = req.headers;
    if (
      authorization !== undefined &&
      !authorization.startsWith('Bearer ') &&
      !authorization.startsWith('Basic ')
    ) {
      res.status(401).end();
      return;
    }
    if (healthService.ready()) {
      const etag = healthService.etag();
      // Conditional GET: if there's an active ETag and the client already has
      // it, tell them it hasn't changed rather than re-sending the body.
      if (etag !== undefined && req.headers['if-none-match'] === etag) {
        res.status(304).end();
        return;
      }
      if (etag !== undefined) {
        res.setHeader('ETag', etag);
      }
      responder(res).success<HealthResponse>({ status: 'up' });
    } else {
      responder(res).status<HealthResponse>(503, { status: 'down' });
    }
  };

export const usersByPath: (deps: UserServiceDependencies) => RequestHandler =
  ({ userRepository }: UserServiceDependencies) =>
  (req: Request, res: Response) => {
    const { userId } = req.params;
    if (typeof userId !== 'string') throw new Error('No userID provided');
    responder(res).success<User>(
      makeUserService({ userRepository }).getUser(userId),
    );
  };

export const usersByQuery: (deps: UserServiceDependencies) => RequestHandler =
  ({ userRepository }: UserServiceDependencies) =>
  (req: Request, res: Response) => {
    const { id } = req.query;
    if (typeof id !== 'string') throw new Error('No userID provided');
    responder(res).success<User>(
      makeUserService({ userRepository }).getUser(id),
    );
  };

export const userTags: (deps: UserServiceDependencies) => RequestHandler =
  ({ userRepository }: UserServiceDependencies) =>
  (req: Request, res: Response) => {
    const { userId } = req.params;
    if (typeof userId !== 'string') throw new Error('No userID provided');
    responder(res).success<UserTagsResponse>({
      tags: makeUserService({ userRepository }).getUserTags(userId),
    });
  };

type WireNewUser = {
  name: string;
  /** base64 encoded */
  avatar?: string;
  /** A JSON string */
  preferences?: string;
};

const isWireNewUser = (body: unknown): body is WireNewUser =>
  typeof body === 'object' &&
  body !== null &&
  'name' in body &&
  typeof body.name === 'string' &&
  (!('avatar' in body) || typeof body.avatar === 'string') &&
  (!('preferences' in body) || typeof body.preferences === 'string');

const fromWireNewUser = ({
  name,
  avatar,
  preferences,
}: WireNewUser): NewUser => ({
  name,
  ...(avatar !== undefined
    ? { avatar: Buffer.from(avatar, 'base64').toString() }
    : {}),
  ...(preferences !== undefined
    ? { preferences: JSON.parse(preferences) }
    : {}),
});

export const createUser: (deps: UserServiceDependencies) => RequestHandler =
  ({ userRepository }: UserServiceDependencies) =>
  (req: Request, res: Response) => {
    const { body }: { body: unknown } = req;
    if (!isWireNewUser(body)) {
      responder(res).error({ message: 'Invalid user' });
      return;
    }
    responder(res).status<User>(
      201,
      makeUserService({ userRepository }).createUser(fromWireNewUser(body)),
    );
  };
