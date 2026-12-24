import { describe, it, expect, beforeEach, afterEach } from 'vitest';
import * as fs from 'node:fs';
import * as os from 'node:os';
import * as path from 'node:path';

import {
  ContractCaseDefiner,
  changeLogLevel,
  willCallFunction,
  FunctionExecutorConfig,
} from './index.js';
import type { LogLevel } from './index.js';
import {
  makeRecordingPrinter,
  RecordingPrinter,
} from './__tests__/fixtures/RecordingPrinter.js';

const contractDetails = {
  consumerName: 'change log level consumer',
  providerName: 'change log level provider',
};

describe('[CORE-RPT-05] changeLogLevel', () => {
  let contractDir: string;
  let printer: RecordingPrinter;

  beforeEach(() => {
    contractDir = fs.mkdtempSync(path.join(os.tmpdir(), 'case-log-level-'));
    printer = makeRecordingPrinter();
  });

  afterEach(() => {
    fs.rmSync(contractDir, { recursive: true, force: true });
  });

  /**
   * FN-CD-02, with the log level changed for the first argument.
   */
  const defineWithLogLevel = async (level: LogLevel) => {
    const definer = new ContractCaseDefiner(
      {
        ...contractDetails,
        contractDir,
        changedContracts: 'OVERWRITE',
        testRunId: 'change-log-level',
        publish: 'NEVER',
        logLevel: 'none',
        printResults: false,
      },
      printer,
    );
    await definer.runInteraction(
      {
        definition: willCallFunction({
          arguments: [changeLogLevel(level, 'example'), 2],
          returnValue: 'example2',
          functionName: 'concatenate',
        }),
      },
      {
        trigger: async (setup: FunctionExecutorConfig) =>
          setup.getFunction(setup.mock.functionHandle)('example', 2),
        testResponse: (result) => {
          expect(result).toBe('example2');
        },
      },
    );
    await definer.endRecord();
  };

  it('[CORE-RPT-05] the printer gets log calls only while that matcher runs', async () => {
    // Each matcher only logs at deepMaintainerDebug, see MaintainerLogs.md
    await defineWithLogLevel('deepMaintainerDebug');

    expect(printer.logs).not.toEqual([]);
    // The wrapped matcher is the first argument, so its location is the
    // arguments' location, then [0], then the location that changeLogLevel adds.
    // The arguments' own location can end with :and[0], so we need to look at
    // the ] before the [0] too.
    expect(
      printer.logs.filter(
        ({ location }) => !location.endsWith('][0]:cascadingContext'),
      ),
    ).toEqual([]);
  });

  it("[CORE-RPT-05] the printer gets no log calls if the level is still 'none'", async () => {
    await defineWithLogLevel('none');
    expect(printer.logs).toEqual([]);
  });
});
