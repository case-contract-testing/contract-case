import { UserNotFoundException } from '../entities/UserNotFoundException.js';
import type { UserService, UserServiceDependencies } from './types.js';

// The tags that a user has if they don't have any of their own
const DEFAULT_TAGS = ['user'];

export const makeUserService = ({
  userRepository,
}: UserServiceDependencies): UserService => {
  const getUser = (id: string) => {
    const user = userRepository.get(id);
    if (user) return user;
    throw new UserNotFoundException(`Unable to find user '${id}'`);
  };
  return {
    getUser,
    getUserTags: (id: string) => getUser(id).tags ?? DEFAULT_TAGS,
    createUser: (user) => userRepository.create(user),
  };
};
