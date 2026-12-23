import {
  AnyCaseMatcher,
  AnyCaseMatcherOrData,
} from '@contract-case/case-plugin-dsl-types';
import { LogLevel, Logger } from '../logger/types';
import { shouldLog } from '../logger/shouldLog';
import {
  addLocation,
  constructMatchContext,
  foldIntoContext,
} from './context';
import { LogLevelContext, MatchContext, ResultFormatter } from './types';

type LogCall = { level: LogLevel; location: string[]; message: string };

const changeLogLevel = (logLevel: LogLevel): AnyCaseMatcher =>
  ({
    '_case:matcher:type': '_case:CascadingContext',
    '_case:matcher:child': 'example',
    '_case:currentRun:context:logLevel': logLevel,
  }) as AnyCaseMatcher;

describe('foldIntoContext', () => {
  let logs: LogCall[];
  let makeLogger: jest.Mock<Logger, [LogLevelContext]>;
  let makeLookup: jest.Mock;
  let parent: MatchContext;

  beforeEach(() => {
    logs = [];
    makeLogger = jest.fn((context: LogLevelContext): Logger => {
      const logAt = (level: LogLevel) => (message: string) => {
        if (shouldLog(context, level)) {
          logs.push({
            level,
            location: context['_case:currentRun:context:location'],
            message,
          });
        }
        return Promise.resolve();
      };
      return {
        error: logAt('error'),
        warn: logAt('warn'),
        debug: logAt('debug'),
        maintainerDebug: logAt('maintainerDebug'),
        deepMaintainerDebug: logAt('deepMaintainerDebug'),
      };
    });
    // The lookup functions log with the context that they were made with
    makeLookup = jest.fn((context: MatchContext) => ({
      lookupVariable: (name: string): AnyCaseMatcherOrData => {
        context.logger.maintainerDebug(`looking up ${name}`);
        return name;
      },
    }));

    const initial = constructMatchContext(
      {} as Parameters<typeof constructMatchContext>[0],
      makeLogger,
      makeLookup,
      {} as ResultFormatter,
      { '_case:currentRun:context:logLevel': 'none' },
      {},
      [],
    );
    parent = addLocation('parent', initial);
    makeLogger.mockClear();
    makeLookup.mockClear();
  });

  describe('with a matcher that changes the log level', () => {
    let child: MatchContext;
    beforeEach(() => {
      child = foldIntoContext(changeLogLevel('maintainerDebug'), parent);
    });

    it('logs at the new level, at the current location', () => {
      child.logger.maintainerDebug('from the child');
      expect(logs).toEqual([
        {
          level: 'maintainerDebug',
          location: ['parent'],
          message: 'from the child',
        },
      ]);
    });

    it('does not log more than the new level', () => {
      child.logger.deepMaintainerDebug('from the child');
      expect(logs).toEqual([]);
    });

    it('uses the new level for the lookup functions', () => {
      child.lookupVariable('userId');
      expect(logs.map(({ message }) => message)).toEqual([
        'looking up userId',
      ]);
    });

    it('does not change the level for the parent', () => {
      parent.logger.error('from the parent');
      expect(logs).toEqual([]);
    });

    it('does not change the level for a sibling', () => {
      foldIntoContext(
        { '_case:matcher:type': 'sibling' } as AnyCaseMatcher,
        parent,
      ).logger.error('from the sibling');
      expect(logs).toEqual([]);
    });

    it('can be quietened again by a matcher below it', () => {
      foldIntoContext(changeLogLevel('none'), child).logger.error(
        'from the grandchild',
      );
      expect(logs).toEqual([]);
    });
  });

  it('does not make a new logger if the matcher has no log level', () => {
    const child = foldIntoContext(
      {
        '_case:matcher:type': 'someMatcher',
        '_case:context:matchBy': 'type',
      } as AnyCaseMatcher,
      parent,
    );
    expect(child['_case:context:matchBy']).toBe('type');
    expect(makeLogger).not.toHaveBeenCalled();
    expect(makeLookup).not.toHaveBeenCalled();
  });

  it('does not make a new logger if the log level is the same', () => {
    foldIntoContext(changeLogLevel('none'), parent);
    expect(makeLogger).not.toHaveBeenCalled();
    expect(makeLookup).not.toHaveBeenCalled();
  });
});
