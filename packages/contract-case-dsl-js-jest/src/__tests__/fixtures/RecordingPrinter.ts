import type { ContractVerifier } from '../../index.js';

/**
 * The printer that `ContractVerifier` accepts as its second constructor
 * argument (the log printer and result printer interfaces from
 * `contract-case-dsl-js-internals`)
 */
export type Printer = NonNullable<
  ConstructorParameters<typeof ContractVerifier>[1]
>;

type BoundaryResult = Awaited<ReturnType<Printer['log']>>;

/**
 * The printer interface expects a `BoundarySuccess` result. This is
 * structurally the same, without depending on the connector package.
 */
const SUCCESS = { resultType: 'Success' } as unknown as BoundaryResult;

export type LogCall = {
  level: string;
  location: string;
  message: string;
};

export type RecordingPrinter = Printer & {
  logs: LogCall[];
  matchErrors: Array<Parameters<Printer['printMatchError']>[0]>;
  messageErrors: Array<Parameters<Printer['printMessageError']>[0]>;
  testTitles: Array<Parameters<Printer['printTestTitle']>[0]>;
};

/**
 * Makes a printer that records every call made to it, and prints nothing
 */
export const makeRecordingPrinter = (): RecordingPrinter => {
  const logs: LogCall[] = [];
  const matchErrors: RecordingPrinter['matchErrors'] = [];
  const messageErrors: RecordingPrinter['messageErrors'] = [];
  const testTitles: RecordingPrinter['testTitles'] = [];

  return {
    logs,
    matchErrors,
    messageErrors,
    testTitles,
    log: async (
      level,
      _timestamp,
      _version,
      _typeString,
      location,
      message,
    ) => {
      logs.push({ level, location, message });
      return SUCCESS;
    },
    printMatchError: async (details) => {
      matchErrors.push(details);
      return SUCCESS;
    },
    printMessageError: async (details) => {
      messageErrors.push(details);
      return SUCCESS;
    },
    printTestTitle: async (details) => {
      testTitles.push(details);
      return SUCCESS;
    },
  };
};
