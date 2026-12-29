import {
  CoreFunctionArgumentsMatcher,
  CoreFunctionErrorResultMatcher,
  CoreFunctionSuccessResultMatcher,
  functionArgumentsMatcher,
  functionReturnSuccessMatcher,
  functionThrowsErrorMatcher,
} from '@contract-case/case-core-plugin-function-dsl';
import { AnyCaseMatcherOrData } from '@contract-case/case-plugin-dsl-types';

/**
 * Matches function arguments.
 *
 * This is used by the function interactions, so you generally don't need to use
 * it directly unless you are a plugin author.
 *
 * @param expectedArguments - The expected arguments (or matchers), in order
 */
export const functionArguments = (
  expectedArguments: AnyCaseMatcherOrData[],
): CoreFunctionArgumentsMatcher =>
  functionArgumentsMatcher(expectedArguments, undefined);

/**
 * Matches function arguments, and names this combination of arguments.
 *
 * This is used by the function interactions, so you generally don't need to use
 * it directly unless you are a plugin author.
 *
 * @param uniqueName - The unique name for this combination of arguments
 * @param expectedArguments - The expected arguments (or matchers), in order
 */
export const functionNamedArguments = (
  uniqueName: string,
  expectedArguments: AnyCaseMatcherOrData[],
): CoreFunctionArgumentsMatcher =>
  functionArgumentsMatcher(expectedArguments, uniqueName);

/**
 * Matches the return value of a function.
 *
 * This is used by the function interactions, so you generally don't need to use
 * it directly unless you are a plugin author.
 *
 * @param returnValue - The expected return value (or a matcher for it)
 * @param responseName - A unique name for this return value, if any
 */
export const functionReturnValue = (
  returnValue: AnyCaseMatcherOrData,
  responseName?: string,
): CoreFunctionSuccessResultMatcher =>
  functionReturnSuccessMatcher(returnValue, responseName);

type ThrownErrorDescription = {
  /** A matcher for the class name of the thrown error */
  errorClassName: AnyCaseMatcherOrData;
  /** A matcher for the message of the thrown error, if any */
  message?: AnyCaseMatcherOrData;
  /** A matcher for the serialised content of the thrown error, if any */
  errorInternals?: AnyCaseMatcherOrData;
  /** A unique name for this error response, if any */
  responseName?: string;
};

/**
 * Matches an error thrown by a function.
 *
 * This is used by the function interactions, so you generally don't need to use
 * it directly unless you are a plugin author.
 *
 * @param error - The description of the thrown error
 */
export const functionThrownError = ({
  errorClassName,
  message,
  errorInternals,
  responseName,
}: ThrownErrorDescription): CoreFunctionErrorResultMatcher =>
  functionThrowsErrorMatcher(
    errorClassName,
    message,
    errorInternals,
    responseName,
  );
