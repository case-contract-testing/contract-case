import { interactions } from '@contract-case/case-definition-dsl';
import {
  AnyCaseMatcher,
  AnyCaseMatcherOrData,
  isLookupableMatcher,
  LookupableMatcher,
} from '@contract-case/case-plugin-dsl-types';
import { isCaseNode } from '@contract-case/case-plugin-base';
import {
  HttpMockRequest,
  HttpMockResponse,
} from '../Matchers/core/http/types.js';
import {
  httpRequestMatcher,
  httpResponseMatcher,
} from '../Matchers/core/http/index.js';

type HttpRequestResponseDescription = {
  /**
   * The request, or a `namedMatch` / `referenceMatch` for it
   */
  request: HttpMockRequest | LookupableMatcher;
  /**
   * The response, or a `namedMatch` / `referenceMatch` for it
   */
  response: HttpMockResponse | LookupableMatcher;
};

/**
 * Maps the description of a request or response to its matcher. For a named
 * match, it's the content that needs to be mapped (if there is any).
 */
const mapDescription = <T extends object>(
  descriptionOrLookup: T | LookupableMatcher,
  toMatcher: (description: T) => AnyCaseMatcher,
): AnyCaseMatcher => {
  if (!isLookupableMatcher(descriptionOrLookup)) {
    return toMatcher(descriptionOrLookup);
  }
  const child = descriptionOrLookup['_case:matcher:child'];
  if (child === undefined || isCaseNode(child)) {
    return descriptionOrLookup;
  }
  const named: LookupableMatcher = {
    ...descriptionOrLookup,
    '_case:matcher:child': toMatcher(child as T),
  };
  return named;
};

export const willSendHttpRequest = ({
  request,
  response,
}: HttpRequestResponseDescription): interactions.http.WillSendHttpRequest =>
  new interactions.http.WillSendHttpRequest({
    request: mapDescription(request, httpRequestMatcher),
    response: mapDescription(response, httpResponseMatcher),
  });

export const willReceiveHttpRequest = ({
  request,
  response,
}: HttpRequestResponseDescription): interactions.http.WillReceiveHttpRequest =>
  new interactions.http.WillReceiveHttpRequest({
    request: mapDescription(request, httpRequestMatcher),
    response: mapDescription(response, httpResponseMatcher),
  });

type FunctionExecutionExample = {
  /** The expected arguments (or matchers) for the function call */
  arguments: AnyCaseMatcherOrData[];
  /**
   * A name for this specific combination of arguments - must be unique in this
   * contract. Useful for identifying the invocation in verification trigger
   * groups.
   */
  invocationName?: string;
  /** A matcher for the return value of the function */
  returnValue: AnyCaseMatcherOrData;
  /**
   * A name for this specific return value - must be unique in this contract.
   * Useful for identifying the response in verification trigger groups.
   */
  responseName?: string;
  functionName: string;
};

/** Requires that the invocation (ie, this combination of arguments) is named */
type WithNamedArguments<T extends { invocationName?: string }> = T & {
  invocationName: string;
};

export const willCallFunction = (
  example: FunctionExecutionExample,
): interactions.functions.WillCallFunction =>
  new interactions.functions.WillCallFunction(example);

export const willReceiveFunctionCall = (
  example: FunctionExecutionExample,
): interactions.functions.WillReceiveFunctionCall =>
  new interactions.functions.WillReceiveFunctionCall(example);

type ThrowingFunctionExecutionExample = {
  /** The expected arguments (or matchers) for the function call */
  arguments: AnyCaseMatcherOrData[];
  /**
   * A name for this specific combination of arguments - must be unique in this
   * contract. Useful for identifying the invocation in verification trigger
   * groups.
   */
  invocationName?: string;
  /** A matcher for the class name of the thrown error */
  errorClassName: AnyCaseMatcherOrData;
  /**
   * A matcher for the message of the thrown error, if any. In general, it's
   * best to rely on the class of the error instead of the specific message.
   */
  message?: AnyCaseMatcherOrData;
  /**
   * A matcher for the serialised content of the thrown error, if any. In
   * Typescript, this is the error's own enumerable properties (excluding the
   * standard `name`, `message`, `stack` and `cause`).
   *
   * This should generally be a last resort - it is usually better to have
   * explicit, distinct error types for each kind of error that callers might
   * care about, and to match on `errorClassName` instead.
   */
  errorInternals?: AnyCaseMatcherOrData;
  /**
   * A name for this specific error response - must be unique in this
   * contract. Useful for identifying the error response in verification
   * trigger groups, especially when the error declares errorInternals.
   */
  responseName?: string;
  functionName: string;
};

export const willCallThrowingFunction = (
  example: ThrowingFunctionExecutionExample,
): interactions.functions.WillCallThrowingFunction =>
  new interactions.functions.WillCallThrowingFunction(example);

export const willReceiveFunctionCallAndThrow = (
  example: ThrowingFunctionExecutionExample,
): interactions.functions.WillReceiveFunctionCallAndThrow =>
  new interactions.functions.WillReceiveFunctionCallAndThrow(example);

/**
 * Defines an interaction that calls a function with a named combination of
 * arguments.
 *
 * This is the same as `willCallFunction`, except that the `invocationName` is required.
 *
 * @param example - The description of the function call
 */
export const willCallFunctionWithNamedArguments = (
  example: WithNamedArguments<FunctionExecutionExample>,
): interactions.functions.WillCallFunction => willCallFunction(example);

/**
 * Defines an interaction that calls a function with a named combination of
 * arguments, where the function throws an error.
 *
 * This is the same as `willCallThrowingFunction`, except that the `invocationName` is required.
 *
 * @param example - The description of the function call
 */
export const willCallThrowingFunctionWithNamedArguments = (
  example: WithNamedArguments<ThrowingFunctionExecutionExample>,
): interactions.functions.WillCallThrowingFunction =>
  willCallThrowingFunction(example);

/**
 * Defines an interaction that receives a function call with a named combination
 * of arguments.
 *
 * This is the same as `willReceiveFunctionCall`, except that the `invocationName` is required.
 *
 * @param example - The description of the function call
 */
export const willReceiveNamedArgumentsToFunctionCall = (
  example: WithNamedArguments<FunctionExecutionExample>,
): interactions.functions.WillReceiveFunctionCall =>
  willReceiveFunctionCall(example);

/**
 * Defines an interaction that receives a function call with a named combination
 * of arguments, and throws an error.
 *
 * This is the same as `willReceiveFunctionCallAndThrow`, except that the `invocationName` is required.
 *
 * @param example - The description of the function call
 */
export const willReceiveNamedArgumentsToFunctionCallAndThrow = (
  example: WithNamedArguments<ThrowingFunctionExecutionExample>,
): interactions.functions.WillReceiveFunctionCallAndThrow =>
  willReceiveFunctionCallAndThrow(example);
