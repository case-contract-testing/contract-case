import type { ContractCasePrinter } from '../../index.js';

type BoundaryResult = Awaited<ReturnType<ContractCasePrinter['log']>>;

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

export type RecordingPrinter = ContractCasePrinter & {
  logs: LogCall[];
  matchErrors: Array<Parameters<ContractCasePrinter['printMatchError']>[0]>;
  messageErrors: Array<Parameters<ContractCasePrinter['printMessageError']>[0]>;
  testTitles: Array<Parameters<ContractCasePrinter['printTestTitle']>[0]>;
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
