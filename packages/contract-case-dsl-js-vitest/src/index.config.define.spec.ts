import { describe, it, expect, beforeEach, afterEach } from 'vitest';
import * as fs from 'node:fs';
import * as os from 'node:os';
import * as path from 'node:path';

// These imports are from Case
import {
  ContractCaseDefiner,
  willCallFunction,
  FunctionExecutorConfig,
} from './index.js';
import type { ContractCaseConfig } from './index.js';

const MISSING_BASE_URL_MESSAGE =
  "Can't access a broker without specifying the base URL";

const testRunId =
  process.env['VITEST_POOL_ID'] || 'VITEST_POOL_ID_WAS_UNDEFINED';

const makeDefiner = (config: ContractCaseConfig) =>
  new ContractCaseDefiner({
    testRunId,
    publish: 'NEVER',
    printResults: false,
    ...config,
  });

/**
 * Runs one FC-01-style interaction (`zeroArgs()`, which returns `returnValue`)
 */
const runZeroArgsInteraction = (
  contract: ContractCaseDefiner,
  returnValue: string | null = null,
) =>
  contract.runInteraction(
    {
      definition: willCallFunction({
        arguments: [],
        returnValue,
        functionName: 'zeroArgs',
      }),
    },
    {
      trigger: async (setup: FunctionExecutorConfig) =>
        setup.getFunction(setup.mock.functionHandle)(),
      testResponse: (result) => {
        expect(result).toEqual(returnValue);
      },
    },
  );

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

  describe('[CFG-03] loading a plugin that is not installed', () => {
    it('fails with a configuration error that names the package', async () => {
      const contract = makeDefiner({
        consumerName: 'missing plugin consumer',
        providerName: 'missing plugin provider',
        contractDir: tempDir,
      });
      const error = await contract
        .loadPlugins('definitely-not-an-installed-plugin')
        .then(
          () => undefined,
          (e: unknown) => e,
        );
      expect(error).toMatchObject({ name: 'ContractCaseConfigurationError' });
      expect((error as Error).message).toContain(
        'definitely-not-an-installed-plugin',
      );
    });
  });

  describe("[CFG-04] contractsToWrite: ['main']", () => {
    it('reports exactly one contract path', async () => {
      const contract = makeDefiner({
        consumerName: 'Write Main Only',
        providerName: 'No Provider',
        contractDir: tempDir,
        changedContracts: 'OVERWRITE',
        contractsToWrite: ['main'],
      });
      await runZeroArgsInteraction(contract);
      const result = await contract.endRecord();
      expect(result.contractPaths).toHaveLength(1);
    });
  });

  describe("[CFG-05] contractsToWrite: ['hash']", () => {
    it('reports exactly one contract path', async () => {
      const contract = makeDefiner({
        consumerName: 'Write Hash Only',
        providerName: 'No Provider',
        contractDir: tempDir,
        changedContracts: 'OVERWRITE',
        contractsToWrite: ['hash'],
      });
      await runZeroArgsInteraction(contract);
      const result = await contract.endRecord();
      expect(result.contractPaths).toHaveLength(1);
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
      await runZeroArgsInteraction(contract, null);
      const result = await contract.endRecord();
      existingContractPath = result.contractPaths[0] as string;
    });

    describe("[CFG-06] changedContracts default ('FAIL')", () => {
      it('fails endRecord() with an OVERWRITE_CONTRACTS_NEEDED configuration error', async () => {
        const contract = makeDefiner({
          ...contractDetails,
          contractDir: tempDir,
        });
        await runZeroArgsInteraction(contract, 'a different return value');
        await expect(contract.endRecord()).rejects.toMatchObject({
          name: 'ContractCaseConfigurationError',
          contractCaseErrorCode: 'OVERWRITE_CONTRACTS_NEEDED',
        });
      });
    });

    describe("[CFG-08] changedContracts: 'OVERWRITE'", () => {
      it('succeeds, and writes the new interaction to disk', async () => {
        const contract = makeDefiner({
          ...contractDetails,
          contractDir: tempDir,
          changedContracts: 'OVERWRITE',
        });
        await runZeroArgsInteraction(contract, 'a different return value');
        const result = await contract.endRecord();

        expect(result.contractPaths).toEqual([existingContractPath]);
        expect(fs.readFileSync(existingContractPath, 'utf-8')).toContain(
          'a different return value',
        );
      });
    });
  });

  describe('[CFG-09] contractDir (definer)', () => {
    it('writes every contract inside the directory', async () => {
      const contract = makeDefiner({
        consumerName: 'contract dir consumer',
        providerName: 'contract dir provider',
        contractDir: tempDir,
        changedContracts: 'OVERWRITE',
      });
      await runZeroArgsInteraction(contract);
      const result = await contract.endRecord();

      expect(result.contractPaths.length).toBeGreaterThan(0);
      result.contractPaths.forEach((contractPath) => {
        expect(path.resolve(contractPath)).toMatch(
          new RegExp(`^${path.resolve(tempDir)}/`),
        );
      });
    });
  });

  describe('[CFG-10] contractFilename', () => {
    it('writes the main contract to exactly that path', async () => {
      const contractFilename = path.join(tempDir, 'exactly-this-file.json');
      const contract = makeDefiner({
        consumerName: 'contract filename consumer',
        providerName: 'contract filename provider',
        contractFilename,
        changedContracts: 'OVERWRITE',
      });
      await runZeroArgsInteraction(contract);
      const result = await contract.endRecord();

      expect(result.contractPaths).toContain(contractFilename);
      expect(fs.existsSync(contractFilename)).toBe(true);
    });
  });

  // CFG-11 is missing: the core doesn't apply adviceOverrides to the
  // NO_INTERACTIONS_DEFINED error, so the custom advice never appears.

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

    describe('[CFG-12] publish reaches the core', () => {
      it("fails endRecord() with an INVALID_CONFIG configuration error with publish: 'ALWAYS'", async () => {
        const contract = makeDefiner({
          ...contractDetails,
          contractDir: tempDir,
          changedContracts: 'OVERWRITE',
          publish: 'ALWAYS',
        });
        await runZeroArgsInteraction(contract);
        await expect(contract.endRecord()).rejects.toMatchObject({
          name: 'ContractCaseConfigurationError',
          contractCaseErrorCode: 'INVALID_CONFIG',
          message: expect.stringContaining(MISSING_BASE_URL_MESSAGE),
        });
      });

      it("succeeds with publish: 'NEVER'", async () => {
        const contract = makeDefiner({
          ...contractDetails,
          contractDir: tempDir,
          changedContracts: 'OVERWRITE',
          publish: 'NEVER',
        });
        await runZeroArgsInteraction(contract);
        await expect(contract.endRecord()).resolves.toMatchObject({
          contractPaths: expect.any(Array),
        });
      });
    });

    describe('[CFG-15] config supplied by the environment', () => {
      beforeEach(() => {
        // Nothing listens here. We only need the broker URL to be set
        process.env['CASE_BROKER_BASEURL'] = 'http://localhost:8111';
      });

      it('no longer fails because the broker base URL is missing', async () => {
        const contract = makeDefiner({
          ...contractDetails,
          contractDir: tempDir,
          changedContracts: 'OVERWRITE',
          publish: 'ALWAYS',
        });
        await runZeroArgsInteraction(contract);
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
