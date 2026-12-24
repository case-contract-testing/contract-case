import {
  describe,
  it,
  expect,
  beforeAll,
  afterAll,
  beforeEach,
  afterEach,
} from 'vitest';
import { execFileSync } from 'node:child_process';
import * as fs from 'node:fs';
import * as os from 'node:os';
import * as path from 'node:path';

import {
  ContractCaseDefiner,
  ContractVerifier,
  willCallFunction,
  FunctionExecutorConfig,
} from './index.js';
import type { ContractCaseConfig, StateHandlers } from './index.js';
import {
  FakeBroker,
  RecordedRequest,
  startFakeBroker,
} from './__tests__/fixtures/FakeBroker.js';

// These tests publish, so they must never be able to reach a real broker, even
// when CI's CASE_BROKER_* variables are set. So:
// - they always configure the fake broker's URL and made-up credentials, and
// - the environment's broker is replaced with a second fake broker, which must
//   never receive anything.

// Resolved when this file loads, because these tests change directory
const FUNCTION_CALLER_CONTRACT = path.resolve(
  './src/__tests__/fixtures/verifier-contracts/function-execution/function-caller-main.case.json',
);
const CONTRACT_CASE_CLI = path.resolve(
  '../contract-case-cli/dist/bin/ContractCase.js',
);

const CONFIG_TOKEN = 'made-up-token-from-config';
const ENVIRONMENT_TOKEN = 'made-up-token-from-environment';

const CONSUMER_NAME = 'publishing consumer';
const PROVIDER_NAME = 'publishing provider';

// CASE_CONNECTOR_* and CASE_MAINTAINER_* don't configure the broker
const isCaseConfigVariable = (name: string) =>
  name.startsWith('CASE_') && !/^CASE_(CONNECTOR|MAINTAINER)_/.test(name);

const withoutCaseConfig = (environment: NodeJS.ProcessEnv) =>
  Object.fromEntries(
    Object.entries(environment).filter(([name]) => !isCaseConfigVariable(name)),
  );

const git = (cwd: string, ...args: string[]) =>
  execFileSync(
    'git',
    [
      ...['-c', 'user.name=test'],
      ...['-c', 'user.email=test@example.com'],
      ...['-c', 'commit.gpgsign=false'],
      ...['-c', 'tag.gpgsign=false'],
      ...args,
    ],
    {
      cwd,
      encoding: 'utf-8',
      // When this runs in a git hook, git's own variables would point these
      // commands at this repository, instead of the temporary one
      env: Object.fromEntries(
        Object.entries(process.env).filter(
          ([name]) => !name.startsWith('GIT_'),
        ),
      ),
    },
  ).trim();

describe('contract broker', () => {
  let startingDirectory: string;
  let savedEnvironment: NodeJS.ProcessEnv;
  let tempDir: string;
  let gitSha: string;

  let broker: FakeBroker;
  let environmentBroker: FakeBroker;

  beforeAll(() => {
    startingDirectory = process.cwd();
    tempDir = fs.mkdtempSync(path.join(os.tmpdir(), 'case-broker-'));

    // The published version comes from the git repository in the current
    // directory. CI's checkout might have no tags, so we make our own.
    const repository = path.join(tempDir, 'repository');
    fs.mkdirSync(repository);
    git(repository, 'init', '--quiet', '--initial-branch=test-branch');
    git(repository, 'commit', '--quiet', '--allow-empty', '-m', 'test commit');
    git(repository, 'tag', 'v1.2.3');
    gitSha = git(repository, 'rev-parse', 'HEAD');
    process.chdir(repository);
  });

  afterAll(() => {
    process.chdir(startingDirectory);
    fs.rmSync(tempDir, { recursive: true, force: true });
  });

  beforeEach(async () => {
    [broker, environmentBroker] = await Promise.all([
      startFakeBroker(FUNCTION_CALLER_CONTRACT),
      startFakeBroker(),
    ]);

    savedEnvironment = { ...process.env };
    Object.keys(process.env)
      .filter(isCaseConfigVariable)
      .forEach((name) => {
        delete process.env[name];
      });
    process.env['CASE_BROKER_BASEURL'] = environmentBroker.url;
    process.env['CASE_BROKER_CI_TOKEN'] = ENVIRONMENT_TOKEN;
  });

  afterEach(async () => {
    Object.keys(process.env)
      .filter(isCaseConfigVariable)
      .forEach((name) => {
        delete process.env[name];
      });
    Object.assign(process.env, savedEnvironment);
    await Promise.all([broker.stop(), environmentBroker.stop()]);
  });

  /** Defines the caller stand-in (FN-CD-01) with `publish: 'ALWAYS'` */
  const publishContract = async (config: Partial<ContractCaseConfig>) => {
    const contract = new ContractCaseDefiner({
      consumerName: CONSUMER_NAME,
      providerName: PROVIDER_NAME,
      contractDir: path.join(tempDir, 'defined-contracts'),
      changedContracts: 'OVERWRITE',
      testRunId: 'broker-tests',
      printResults: false,
      publish: 'ALWAYS',
      brokerBaseUrl: broker.url,
      ...config,
    });
    await contract.runInteraction(
      {
        definition: willCallFunction({
          arguments: [],
          returnValue: null,
          functionName: 'zeroArgs',
        }),
      },
      {
        trigger: async (setup: FunctionExecutorConfig) =>
          setup.getFunction(setup.mock.functionHandle)(),
        testResponse: (result) => {
          expect(result).toBeNull();
        },
      },
    );
    await contract.endRecord();
  };

  const onlyRequest = async (): Promise<RecordedRequest> => {
    const requests = await broker.requests();
    expect(requests).toHaveLength(1);
    return requests[0] as RecordedRequest;
  };

  it('[BRK-01] publishes the contract, with brokerCiAccessToken as a bearer token', async () => {
    await publishContract({ brokerCiAccessToken: CONFIG_TOKEN });

    const request = await onlyRequest();
    expect(request).toMatchObject({
      method: 'POST',
      path: '/contracts/publish',
      headers: { authorization: `Bearer ${CONFIG_TOKEN}` },
      body: {
        pacticipantName: CONSUMER_NAME,
        branch: 'test-branch',
        contracts: [
          { consumerName: CONSUMER_NAME, providerName: PROVIDER_NAME },
        ],
      },
    });
    const { content } = (request.body as { contracts: [{ content: string }] })
      .contracts[0];
    expect(
      JSON.parse(Buffer.from(content, 'base64').toString('utf-8')),
    ).toMatchObject({
      contractType: 'case::contract',
      description: { consumerName: CONSUMER_NAME, providerName: PROVIDER_NAME },
      examples: [{ result: 'VERIFIED' }],
    });
    // The configuration takes precedence over the environment
    expect(await environmentBroker.requests()).toEqual([]);
  });

  it('[BRK-02] publishes the contract, with brokerBasicAuth as basic auth', async () => {
    // A token takes precedence over basic auth, wherever the token comes from
    delete process.env['CASE_BROKER_CI_TOKEN'];
    await publishContract({
      brokerBasicAuth: { username: 'some-user', password: 'some:password' },
    });

    const credentials = Buffer.from('some-user:some:password').toString(
      'base64',
    );
    expect(await onlyRequest()).toMatchObject({
      method: 'POST',
      path: '/contracts/publish',
      headers: { authorization: `Basic ${credentials}` },
      body: { pacticipantName: CONSUMER_NAME },
    });
    expect(await environmentBroker.requests()).toEqual([]);
  });

  describe('[BRK-03] autoVersionFrom', () => {
    it("[BRK-03] publishes the git SHA as the version with 'GIT_SHA'", async () => {
      await publishContract({
        brokerCiAccessToken: CONFIG_TOKEN,
        autoVersionFrom: 'GIT_SHA',
      });
      expect((await onlyRequest()).body).toMatchObject({
        pacticipantVersionNumber: gitSha,
      });
      expect(await environmentBroker.requests()).toEqual([]);
    });

    it("[BRK-03] publishes the version from the git tag with 'TAG'", async () => {
      await publishContract({
        brokerCiAccessToken: CONFIG_TOKEN,
        autoVersionFrom: 'TAG',
      });
      expect((await onlyRequest()).body).toMatchObject({
        pacticipantVersionNumber: '1.2.3',
      });
      expect(await environmentBroker.requests()).toEqual([]);
    });
  });

  describe('verifying contracts from the broker', () => {
    beforeEach(() => {
      // The CLI and the verifier have the same default contractDir, relative to
      // the current directory. The CLI only takes the URL from the environment.
      execFileSync(
        process.execPath,
        [CONTRACT_CASE_CLI, 'download-contracts', 'function execution'],
        {
          env: {
            ...withoutCaseConfig(process.env),
            CASE_BROKER_BASEURL: broker.url,
            CASE_BROKER_CI_TOKEN: CONFIG_TOKEN,
          },
        },
      );
    });

    afterEach(() => {
      fs.rmSync('case-contracts', { recursive: true, force: true });
    });

    /** FN-IV-01, with no contractDir */
    const verifyDownloadedContract = async (publish: 'ALWAYS' | 'NEVER') => {
      const store = new Map<string, string>();
      const stateHandlers: StateHandlers = {
        'The map is not null': () => {
          store.clear();
        },
        "The key 'foo' is set to 'bar'": () => {
          store.set('foo', 'bar');
        },
      };
      const verifier = new ContractVerifier({
        providerName: 'function execution',
        throwOnFail: true,
        printResults: false,
        stateHandlers,
        publish,
        brokerBaseUrl: broker.url,
        brokerCiAccessToken: CONFIG_TOKEN,
      });
      verifier.registerFunction('zeroArgs', () => null);
      verifier.registerFunction('concatenate', (a, b) => `${a}${b}`);
      verifier.registerFunction('keyValueStore', (key: string) =>
        store.get(key),
      );

      const contracts = verifier.prepareVerificationTests();
      // eslint-disable-next-line no-restricted-syntax
      for (const contract of contracts) {
        // eslint-disable-next-line no-restricted-syntax
        for (const test of contract.testHandles) {
          // eslint-disable-next-line no-await-in-loop
          await verifier.runPreparedTest(test);
        }
        // eslint-disable-next-line no-await-in-loop
        await verifier.closePreparedVerification(contract.contractIndex);
      }
      return contracts;
    };

    it('[BRK-04] verifies the contract downloaded from the broker', async () => {
      const contracts = await verifyDownloadedContract('NEVER');

      expect(contracts.map(({ description }) => description)).toEqual([
        {
          consumerName: 'function caller',
          providerName: 'function execution',
        },
      ]);
      expect(contracts.flatMap(({ testHandles }) => testHandles)).toHaveLength(
        3,
      );
      expect(
        (await broker.requests()).map((r) => `${r.method} ${r.path}`),
      ).toEqual([
        'POST /pacts/provider/function%20execution/for-verification',
        'GET /contracts/0',
      ]);
      expect(await environmentBroker.requests()).toEqual([]);
    });

    it('[BRK-05] publishes the verification result', async () => {
      await verifyDownloadedContract('ALWAYS');

      expect((await broker.requests()).slice(2)).toEqual([
        expect.objectContaining({
          method: 'POST',
          path: '/contracts/0/verification-results',
          headers: expect.objectContaining({
            authorization: `Bearer ${CONFIG_TOKEN}`,
          }),
          body: expect.objectContaining({
            success: true,
            providerApplicationVersion: '1.2.3',
            branch: 'test-branch',
          }),
        }),
      ]);
      expect(await environmentBroker.requests()).toEqual([]);
    });
  });
});
