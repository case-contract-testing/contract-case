/**
 * Whether this value can be treated as an Error.
 *
 * This doesn't use `instanceof`, because some test frameworks (eg jest) run
 * tests in a separate context, where the errors thrown by node's own modules
 * aren't instances of that context's `Error`.
 */
export const isErrorLike = (value: unknown): value is Error =>
  typeof value === 'object' &&
  value !== null &&
  'message' in value &&
  typeof value.message === 'string';
