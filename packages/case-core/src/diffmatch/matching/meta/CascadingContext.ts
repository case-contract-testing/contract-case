import {
  CoreCascadingMatcher,
  CASCADING_CONTEXT_MATCHER_TYPE,
} from '@contract-case/case-entities-internal';
import {
  addLocation,
  MatchContext,
  MatchResult,
  MatcherExecutor,
} from '@contract-case/case-plugin-base';
import { AnyData } from '@contract-case/case-plugin-dsl-types';

/**
 * The logger and lookup functions hold on to the context they were made with,
 * and are only remade by `addLocation`. This matcher exists to change the
 * context, so we always add a location before descending. Otherwise, the child
 * would be given functions that still use the old context.
 */
const childContext = (matchContext: MatchContext): MatchContext =>
  addLocation(':cascadingContext', matchContext);

const check = (
  matcher: CoreCascadingMatcher,
  matchContext: MatchContext,
  actual: unknown,
): Promise<MatchResult> | MatchResult =>
  matchContext.descendAndCheck(
    matcher['_case:matcher:child'],
    childContext(matchContext),
    actual,
  );

const strip = (
  matcher: CoreCascadingMatcher,
  matchContext: MatchContext,
): AnyData =>
  matchContext.descendAndStrip(
    matcher['_case:matcher:child'],
    childContext(matchContext),
  );

export const CascadingContext: MatcherExecutor<
  typeof CASCADING_CONTEXT_MATCHER_TYPE,
  CoreCascadingMatcher
> = {
  describe: (matcher, matchContext) =>
    matchContext.descendAndDescribe(
      matcher['_case:matcher:child'],
      childContext(matchContext),
    ),
  check,
  strip,
  validate: (matcher, matchContext) =>
    matchContext.descendAndValidate(
      matcher['_case:matcher:child'],
      childContext(matchContext),
    ),
};
