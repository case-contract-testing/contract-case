import { describe, it, expect, beforeEach, afterEach } from 'vitest';
import * as fs from 'node:fs';
import * as os from 'node:os';
import * as path from 'node:path';

import {
  makeDefiner,
  runCallerStandIn,
} from './__tests__/fixtures/callerStandIn.js';
import { ContractVerifier } from './index.js';

/**
 * Reads the contracts in `contractDir` back, by verifying them with functions
 * that return the given values
 *
 * @returns the number of tests prepared, and the names of the functions that
 * were called (in order)
 */
const verifyFrom = async (
  contractDir: string,
  contractDetails: { consumerName: string; providerName: string },
  returnValues: Record<string, string | null>,
) => {
  const calledFunctions: string[] = [];
  const verifier = new ContractVerifier({
    consumerName: contractDetails.consumerName,
    providerName: contractDetails.providerName,
    contractDir,
    publish: 'NEVER',
    printResults: false,
    throwOnFail: true,
  });
  Object.entries(returnValues).forEach(([functionName, returnValue]) => {
    verifier.registerFunction(functionName, () => {
      calledFunctions.push(functionName);
      return returnValue;
    });
  });

  const contracts = verifier.prepareVerificationTests();
  await contracts.reduce(
    (previousContract, { testHandles, contractIndex }) =>
      testHandles
        .reduce(
          (previousTest, test) =>
            previousTest.then(() => verifier.runPreparedTest(test)),
          previousContract,
        )
        .then(() => verifier.closePreparedVerification(contractIndex)),
    Promise.resolve(),
  );
  return {
    testCount: contracts.flatMap(({ testHandles }) => testHandles).length,
    calledFunctions,
  };
};

describe('writing contract files', () => {
  let tempDir: string;

  beforeEach(() => {
    // Contracts written by this file go to a temporary directory, so that they
    // never overwrite the committed contracts
    tempDir = fs.mkdtempSync(path.join(os.tmpdir(), 'case-files-'));
  });

  afterEach(() => {
    fs.rmSync(tempDir, { recursive: true, force: true });
  });

  describe('round trip', () => {
    it('[CORE-FILE-01] verifies exactly the interactions that were defined', async () => {
      const contractDetails = {
        consumerName: 'round trip consumer',
        providerName: 'round trip provider',
      };
      const contract = makeDefiner({
        ...contractDetails,
        contractDir: tempDir,
        changedContracts: 'OVERWRITE',
        // By default, the same contract is written twice (as main and hash), and
        // then the verifier runs each interaction once per file
        contractsToWrite: ['main'],
      });
      await runCallerStandIn(contract, null, 'firstFunction');
      await runCallerStandIn(contract, null, 'secondFunction');
      await contract.endRecord();

      await expect(
        verifyFrom(tempDir, contractDetails, {
          firstFunction: null,
          secondFunction: null,
        }),
      ).resolves.toEqual({
        testCount: 2,
        calledFunctions: ['firstFunction', 'secondFunction'],
      });
    });
  });

  describe("contractsToWrite: ['main']", () => {
    it('[CORE-FILE-02] reports exactly one contract path, and the file exists', async () => {
      const contract = makeDefiner({
        consumerName: 'Write Main Only',
        providerName: 'No Provider',
        contractDir: tempDir,
        changedContracts: 'OVERWRITE',
        contractsToWrite: ['main'],
      });
      await runCallerStandIn(contract);
      const result = await contract.endRecord();
      expect(result.contractPaths).toHaveLength(1);
      expect(fs.existsSync(result.contractPaths[0] as string)).toBe(true);
    });
  });

  describe("contractsToWrite: ['hash']", () => {
    it('[CORE-FILE-03] reports exactly one contract path, and the file exists', async () => {
      const contract = makeDefiner({
        consumerName: 'Write Hash Only',
        providerName: 'No Provider',
        contractDir: tempDir,
        changedContracts: 'OVERWRITE',
        contractsToWrite: ['hash'],
      });
      await runCallerStandIn(contract);
      const result = await contract.endRecord();
      expect(result.contractPaths).toHaveLength(1);
      expect(fs.existsSync(result.contractPaths[0] as string)).toBe(true);
    });
  });

  describe('when a contract is already on disk', () => {
    const contractDetails = {
      consumerName: 'changed contract consumer',
      providerName: 'changed contract provider',
      contractsToWrite: ['main' as const],
    };

    let existingContractPath: string;

    beforeEach(async () => {
      const contract = makeDefiner({
        ...contractDetails,
        contractDir: tempDir,
        changedContracts: 'OVERWRITE',
      });
      await runCallerStandIn(contract, null);
      const result = await contract.endRecord();
      existingContractPath = result.contractPaths[0] as string;
    });

    describe("changedContracts default ('FAIL')", () => {
      it('[CORE-FILE-04] fails endRecord() with an OVERWRITE_CONTRACTS_NEEDED configuration error', async () => {
        const contract = makeDefiner({
          ...contractDetails,
          contractDir: tempDir,
        });
        await runCallerStandIn(contract, 'a different return value');
        await expect(contract.endRecord()).rejects.toMatchObject({
          name: 'ContractCaseConfigurationError',
          contractCaseErrorCode: 'OVERWRITE_CONTRACTS_NEEDED',
        });
      });
    });

    describe("changedContracts: 'OVERWRITE'", () => {
      it('[CORE-FILE-05] succeeds, and verifying then runs the new interaction too', async () => {
        const contract = makeDefiner({
          ...contractDetails,
          contractDir: tempDir,
          changedContracts: 'OVERWRITE',
        });
        await runCallerStandIn(contract, null);
        await runCallerStandIn(contract, 'new value', 'newFunction');
        const result = await contract.endRecord();
        expect(result.contractPaths).toEqual([existingContractPath]);

        await expect(
          verifyFrom(tempDir, contractDetails, {
            zeroArgs: null,
            newFunction: 'new value',
          }),
        ).resolves.toEqual({
          testCount: 2,
          calledFunctions: ['zeroArgs', 'newFunction'],
        });
      });
    });
  });

  describe('contractDir (definer)', () => {
    it('[CORE-FILE-06] writes every contract inside the directory', async () => {
      const contract = makeDefiner({
        consumerName: 'contract dir consumer',
        providerName: 'contract dir provider',
        contractDir: tempDir,
        changedContracts: 'OVERWRITE',
      });
      await runCallerStandIn(contract);
      const result = await contract.endRecord();

      expect(result.contractPaths.length).toBeGreaterThan(0);
      result.contractPaths.forEach((contractPath) => {
        // startsWith, not a regex: Windows paths contain regex metacharacters
        expect(
          path
            .resolve(contractPath)
            .startsWith(`${path.resolve(tempDir)}${path.sep}`),
        ).toBe(true);
      });
    });
  });

  describe('contractFilename', () => {
    it('[CORE-FILE-07] writes the main contract to exactly that path', async () => {
      const contractFilename = path.join(tempDir, 'exactly-this-file.json');
      const contract = makeDefiner({
        consumerName: 'contract filename consumer',
        providerName: 'contract filename provider',
        contractFilename,
        changedContracts: 'OVERWRITE',
      });
      await runCallerStandIn(contract);
      const result = await contract.endRecord();

      expect(result.contractPaths).toContain(contractFilename);
      expect(fs.existsSync(contractFilename)).toBe(true);
    });
  });
});
