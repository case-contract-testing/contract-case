import { describe, it, expect, beforeEach, afterEach } from 'vitest';

import * as fs from 'node:fs';
import * as os from 'node:os';
import * as path from 'node:path';

import {
  makeDefiner,
  runCallerStandIn,
} from './__tests__/fixtures/callerStandIn.js';

// BRK-06 and BRK-07, which don't need a broker. The other BRK cases are in
// index.broker.spec.ts.

const MISSING_BASE_URL_MESSAGE =
  "Can't access a broker without specifying the base URL";

describe('broker configuration', () => {
  let tempDir: string;

  beforeEach(() => {
    // Contracts written by this file go to a temporary directory, so that they
    // never overwrite the committed contracts
    tempDir = fs.mkdtempSync(path.join(os.tmpdir(), 'case-broker-config-'));
  });

  afterEach(() => {
    fs.rmSync(tempDir, { recursive: true, force: true });
  });

  describe('with no broker configured in the environment', () => {
    const contractDetails = {
      consumerName: 'publishing consumer',
      providerName: 'publishing provider',
    };

    let savedEnvironment: Record<string, string | undefined>;

    beforeEach(() => {
      savedEnvironment = Object.fromEntries(
        Object.entries(process.env).filter(
          ([key]) =>
            key.startsWith('CASE_BROKER_') || key.startsWith('CASE_broker'),
        ),
      );
      Object.keys(savedEnvironment).forEach((key) => {
        delete process.env[key];
      });
    });

    afterEach(() => {
      Object.keys(process.env)
        .filter(
          (key) =>
            key.startsWith('CASE_BROKER_') || key.startsWith('CASE_broker'),
        )
        .forEach((key) => {
          delete process.env[key];
        });
      Object.entries(savedEnvironment).forEach(([key, value]) => {
        process.env[key] = value;
      });
    });

    describe('publish reaches the core', () => {
      it("[BRK-06] fails endRecord() with an INVALID_CONFIG configuration error with publish: 'ALWAYS'", async () => {
        const contract = makeDefiner({
          ...contractDetails,
          contractDir: tempDir,
          changedContracts: 'OVERWRITE',
          publish: 'ALWAYS',
        });
        await runCallerStandIn(contract);
        await expect(contract.endRecord()).rejects.toMatchObject({
          name: 'ContractCaseConfigurationError',
          contractCaseErrorCode: 'INVALID_CONFIG',
          message: expect.stringContaining(MISSING_BASE_URL_MESSAGE),
        });
      });

      it("[BRK-06] succeeds with publish: 'NEVER'", async () => {
        const contract = makeDefiner({
          ...contractDetails,
          contractDir: tempDir,
          changedContracts: 'OVERWRITE',
          publish: 'NEVER',
        });
        await runCallerStandIn(contract);
        await expect(contract.endRecord()).resolves.toMatchObject({
          contractPaths: expect.any(Array),
        });
      });
    });

    describe('config supplied by the environment', () => {
      beforeEach(() => {
        // Nothing listens here. We only need the broker URL to be set
        process.env['CASE_BROKER_BASEURL'] = 'http://localhost:8111';
      });

      it('[BRK-07] no longer fails because the broker base URL is missing', async () => {
        const contract = makeDefiner({
          ...contractDetails,
          contractDir: tempDir,
          changedContracts: 'OVERWRITE',
          publish: 'ALWAYS',
        });
        await runCallerStandIn(contract);
        const error = await contract.endRecord().then(
          () => undefined,
          (e: unknown) => e,
        );
        // It still fails, because there's no broker there (and no
        // credentials), but not because of the base URL
        expect(error).toBeInstanceOf(Error);
        expect((error as Error).message).not.toContain(
          MISSING_BASE_URL_MESSAGE,
        );
      });
    });
  });
});
