import { isErrorLike } from './isErrorLike.js';

/**
 * Whether this is an error thrown by an assertion library, instead of an error
 * from the code under test.
 *
 * There's no common base class for these, so this recognises:
 * - `AssertionError`, from `node:assert`, chai and vitest
 * - errors with a `matcherResult`, from jest's `expect`
 */
export const isAssertionError = (error: unknown): boolean =>
  isErrorLike(error) &&
  (error.name === 'AssertionError' || 'matcherResult' in error);
