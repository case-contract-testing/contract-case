import type { UserRepository } from '../types.js';

// This repository doesn't store anything
export const userRepo: UserRepository = {
  get: () => undefined,
  create: ({ name }) => ({ userId: '42', name, active: true, score: 1.5 }),
};
