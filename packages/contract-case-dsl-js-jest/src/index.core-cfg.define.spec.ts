import * as fs from 'node:fs';
import * as os from 'node:os';
import * as path from 'node:path';

import { ErrorCodes } from '@contract-case/case-plugin-base';

import {
  makeDefiner,
  runCallerStandIn,
} from './__tests__/fixtures/callerStandIn.js';
import { startRecordingHealthServer } from './__tests__/fixtures/recordingHealthServer.js';
import {
  ContractCaseDefiner,
  inState,
  willReceiveHttpRequest,
} from './index.js';

describe('defining a contract with no interactions', () => {
  const makeEmptyDefiner = () =>
    new ContractCaseDefiner({
      testRunId:
        process.env['JEST_WORKER_ID'] || 'JEST_WORKER_ID_WAS_UNDEFINED',
      consumerName: 'empty contract consumer',
      providerName: 'empty contract provider',
    });

  it('[CORE-CFG-01] fails to write the contract with a NO_INTERACTIONS_DEFINED error code', async () => {
    await expect(makeEmptyDefiner().endRecord()).rejects.toMatchObject({
      contractCaseErrorCode: ErrorCodes.configuration.NO_INTERACTIONS_DEFINED,
    });
  });

  it('[CORE-CFG-01] fails with a ContractCaseConfigurationError', async () => {
    await expect(makeEmptyDefiner().endRecord()).rejects.toMatchObject({
      name: 'ContractCaseConfigurationError',
    });
  });
});

describe('definition configuration and lifecycle', () => {
  let tempDir: string;

  beforeEach(() => {
    // Contracts written by this file go to a temporary directory, so that they
    // never overwrite the committed contracts
    tempDir = fs.mkdtempSync(path.join(os.tmpdir(), 'case-config-'));
  });

  afterEach(() => {
    fs.rmSync(tempDir, { recursive: true, force: true });
  });

  describe('contract-written result', () => {
    it('[CORE-CFG-02] has the slugs, and the paths of the main and hash contracts', async () => {
      const contract = makeDefiner({
        consumerName: 'written result consumer',
        providerName: 'written result provider',
        contractDir: tempDir,
        changedContracts: 'OVERWRITE',
      });
      await runCallerStandIn(contract);
      const details = await contract.endRecord();

      expect(details.consumerSlug).toBe('written-result-consumer');
      expect(details.providerSlug).toBe('written-result-provider');
      expect(details.contractPaths).toHaveLength(2);
      details.contractPaths.forEach((contractPath) => {
        expect(contractPath.endsWith('.case.json')).toBeTruthy();
      });
    });
  });

  describe('an interaction after endRecord()', () => {
    it('[CORE-CFG-03] fails with a configuration error', async () => {
      const contract = makeDefiner({
        consumerName: 'ended contract consumer',
        providerName: 'ended contract provider',
        contractDir: tempDir,
        changedContracts: 'OVERWRITE',
      });
      await runCallerStandIn(contract);
      await contract.endRecord();

      await expect(runCallerStandIn(contract)).rejects.toMatchObject({
        name: 'ContractCaseConfigurationError',
      });
    });
  });

  describe('per-interaction config override', () => {
    it('[CORE-CFG-06] uses the mockConfig given to the interaction', async () => {
      const server = await startRecordingHealthServer();
      try {
        // HTTP-SD-01
        const contract = makeDefiner({
          consumerName: 'http request consumer',
          providerName: 'http request provider',
          contractDir: tempDir,
          changedContracts: 'OVERWRITE',
          stateHandlers: server.stateHandlers,
          mockConfig: {
            // Nothing listens on this port. If the interaction's mockConfig
            // didn't take effect, the request would go here, and the interaction
            // would fail because the connection is refused
            http: { baseUrlUnderTest: 'http://localhost:8100' },
          },
        });

        await expect(
          contract.runInteraction(
            {
              states: [inState('Server is up')],
              definition: willReceiveHttpRequest({
                request: {
                  method: 'GET',
                  path: '/health',
                  headers: { accept: 'application/json' },
                },
                response: { status: 200, body: { status: 'up' } },
              }),
            },
            { mockConfig: { http: { baseUrlUnderTest: server.baseUrl } } },
          ),
        ).resolves.toBeUndefined();
        await contract.endRecord();
      } finally {
        await server.close();
      }
    });
  });

  describe('adviceOverrides', () => {
    it('[CORE-CFG-07] replaces the advice in the error message', async () => {
      const contractDetails = {
        consumerName: 'changed contract consumer',
        providerName: 'changed contract provider',
        contractsToWrite: ['main' as const],
      };
      const existingContract = makeDefiner({
        ...contractDetails,
        contractDir: tempDir,
        changedContracts: 'OVERWRITE',
      });
      await runCallerStandIn(existingContract, null);
      await existingContract.endRecord();

      const contract = makeDefiner({
        ...contractDetails,
        contractDir: tempDir,
        adviceOverrides: { OVERWRITE_CONTRACTS_NEEDED: 'custom advice' },
      });
      await runCallerStandIn(contract, 'a different return value');
      await expect(contract.endRecord()).rejects.toMatchObject({
        name: 'ContractCaseConfigurationError',
        contractCaseErrorCode: 'OVERWRITE_CONTRACTS_NEEDED',
        message: expect.stringContaining('custom advice'),
      });
    });
  });
});
