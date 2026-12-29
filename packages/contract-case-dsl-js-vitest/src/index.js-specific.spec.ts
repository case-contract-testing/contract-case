import { describe, it, expect, beforeAll, afterAll } from 'vitest';

import * as fs from 'node:fs';
import * as os from 'node:os';
import * as path from 'node:path';

import {
  makeDefiner,
  runCallerStandIn,
} from './__tests__/fixtures/callerStandIn.js';
import { makeRecordingPrinter } from './__tests__/fixtures/RecordingPrinter.js';
import { defineContract, willSendHttpRequest } from './index.js';
import type { ContractCaseConfig } from './index.js';

// These aren't in the DSL test spec, because they test what only the JS wrappers
// have.

const getHealthIsDown = willSendHttpRequest({
  request: { method: 'GET', path: '/health' },
  response: { status: 503 },
});

describe('specific to the JS wrappers', () => {
  let contractDir: string;

  beforeAll(() => {
    // These tests shouldn't touch the committed contracts
    contractDir = fs.mkdtempSync(path.join(os.tmpdir(), 'case-js-specific-'));
  });

  afterAll(() => {
    fs.rmSync(contractDir, { recursive: true, force: true });
  });

  const makeQuietDefiner = (config: ContractCaseConfig) =>
    makeDefiner({ contractDir, logLevel: 'none', ...config });

  // In JS, a trigger can throw before it returns a promise
  describe('a trigger that throws synchronously, in a rejecting interaction', () => {
    it('passes the error to testErrorResponse', async () => {
      const contract = makeQuietDefiner({
        consumerName: 'error reporting http client',
        providerName: 'error reporting http server',
      });
      const syncError = new Error('Thrown synchronously');
      const receivedErrors: Error[] = [];

      // This still fails, because the mock server never got the request
      await expect(
        contract.runRejectingInteraction(
          { definition: getHealthIsDown },
          {
            trigger: () => {
              throw syncError;
            },
            testErrorResponse: (e) => {
              receivedErrors.push(e);
            },
          },
        ),
      ).rejects.toMatchObject({ name: 'ContractCaseConfigurationError' });
      expect(receivedErrors).toEqual([syncError]);
    });
  });

  describe('the defineContract harness', () => {
    const harnessPrinter = makeRecordingPrinter();
    const harnessContractDir = fs.mkdtempSync(
      path.join(os.tmpdir(), 'case-harness-'),
    );
    afterAll(() => {
      fs.rmSync(harnessContractDir, { recursive: true, force: true });
    });

    defineContract(
      {
        consumerName: 'harness consumer',
        providerName: 'harness provider',
        contractDir: harnessContractDir,
        changedContracts: 'OVERWRITE',
        publish: false,
        logLevel: 'none',
        printResults: true,
      },
      (contract) => {
        it('runs an interaction', () =>
          expect(runCallerStandIn(contract)).resolves.toBeUndefined());
      },
      undefined,
      undefined,
      harnessPrinter,
    );

    it('sends its results to the given printer', () => {
      expect(harnessPrinter.testTitles.map((t) => t.kind)).toEqual(['success']);
    });
  });
});
