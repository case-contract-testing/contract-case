import { LogLevel } from '@contract-case/case-plugin-base';
import { AnyCaseMatcherOrData } from '@contract-case/case-plugin-dsl-types';
import {
  CASCADING_CONTEXT_MATCHER_TYPE,
  CoreCascadingMatcher,
  STRING_MATCHER_TYPE,
} from '@contract-case/case-entities-internal';

import { WritingCaseContract } from './core';
import { writerDependencies } from './connectors/dependencies';

// The changeLogLevel matcher itself lives in case-definition-dsl
const changeLogLevel = (
  logLevel: LogLevel,
  child: AnyCaseMatcherOrData,
): CoreCascadingMatcher =>
  ({
    '_case:matcher:type': CASCADING_CONTEXT_MATCHER_TYPE,
    '_case:matcher:child': child,
    '_case:currentRun:context:logLevel': logLevel,
  }) as CoreCascadingMatcher;

describe('changeLogLevel', () => {
  let logLocations: string[];
  let logMessages: string[];

  const checkWithLogLevel = async (
    logLevel: LogLevel,
    matcher: AnyCaseMatcherOrData,
    actual: unknown,
  ) => {
    const contract = new WritingCaseContract(
      {
        consumerName: 'test changeLogLevel consumer',
        providerName: 'test changeLogLevel provider',
      },
      writerDependencies({
        log: (_level, _timestamp, _version, _typeString, location, message) => {
          logLocations.push(location);
          logMessages.push(message);
          return Promise.resolve();
        },
        printMatchError: () => Promise.resolve(),
        printMessageError: () => Promise.resolve(),
        printTestTitle: () => Promise.resolve(),
      }),
      { testRunId: 'MAINTAINER', logLevel },
      ['tests'],
    );
    logLocations = [];
    logMessages = [];
    return contract.checkMatch(matcher, actual);
  };

  beforeEach(() => {
    logLocations = [];
    logMessages = [];
  });

  it('logs only the matchers below it', async () => {
    await checkWithLogLevel(
      'none',
      { quiet: 1, loud: changeLogLevel('deepMaintainerDebug', 'a'), after: 2 },
      { quiet: 1, loud: 'a', after: 2 },
    );
    expect(logLocations).not.toEqual([]);
    expect(
      logLocations.filter((location) => !location.includes('loud')),
    ).toEqual([]);
  });

  it('can silence only the matchers below it', async () => {
    await checkWithLogLevel(
      'deepMaintainerDebug',
      { before: 1, quiet: changeLogLevel('none', { inside: 'a' }), after: 2 },
      { before: 1, quiet: { inside: 'a' }, after: 2 },
    );
    expect(
      logLocations.filter((location) => location.includes('inside')),
    ).toEqual([]);
    expect(
      logLocations.filter((location) => location.includes('before')),
    ).not.toEqual([]);
    expect(
      logLocations.filter((location) => location.includes('after')),
    ).not.toEqual([]);
  });

  it('can silence a direct child that is not a structure', async () => {
    const messagesFromStringMatcher = () =>
      logMessages.filter((message) => message.includes(STRING_MATCHER_TYPE));

    // Confirm that the string matcher does log when it isn't silenced
    await checkWithLogLevel(
      'deepMaintainerDebug',
      { loud: 'a' },
      { loud: 'a' },
    );
    expect(messagesFromStringMatcher()).not.toEqual([]);

    await checkWithLogLevel(
      'deepMaintainerDebug',
      { before: 1, quiet: changeLogLevel('none', 'a'), after: 2 },
      { before: 1, quiet: 'a', after: 2 },
    );
    expect(messagesFromStringMatcher()).toEqual([]);
    expect(
      logLocations.filter((location) => location.includes('after')),
    ).not.toEqual([]);
  });

  describe("the ':cascadingContext' location in errors", () => {
    // Matchers only log at deepMaintainerDebug, so we look at the location in
    // the matching error, which is there at every level.
    const errorsAtLevel = async (level: LogLevel) =>
      (
        await checkWithLogLevel(
          'none',
          { wrapped: changeLogLevel(level, 'a') },
          { wrapped: 'b' },
        )
      ).map((error) => error.toString());

    it.each<LogLevel>(['deepMaintainerDebug', 'maintainerDebug'])(
      'is shown at %s',
      async (level) => {
        expect(await errorsAtLevel(level)).toEqual([
          expect.stringContaining('wrapped:cascadingContext: '),
        ]);
      },
    );

    it.each<LogLevel>(['debug', 'warn', 'error', 'none'])(
      'is hidden at %s',
      async (level) => {
        expect(await errorsAtLevel(level)).toEqual([
          expect.stringContaining('wrapped: '),
        ]);
      },
    );
  });
});
