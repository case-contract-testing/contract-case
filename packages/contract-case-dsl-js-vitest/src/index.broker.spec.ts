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
  anyString,
  ContractCaseDefiner,
  ContractVerifier,
  defineContract,
  encodedStringBase64,
  stringifiedJson,
  willCallFunction,
  willSendHttpRequest,
} from './index.js';
import type {
  ContractCaseConfig,
  FunctionExecutorConfig,
  HttpRequestConfig,
  StateHandlers,
} from './index.js';

// These are contract tests for this wrapper's calls to the broker. In each
// interaction, ContractCase's mock HTTP server plays the broker, and the trigger
// publishes something to it with another definer or verifier.
//
// If you change an interaction here, run this test once with the environment
// variable CASE_changedContracts=OVERWRITE, and commit the result.
//
// These tests publish, so they must never be able to reach a real broker, even
// when CI's CASE_BROKER_* variables are set. While each test runs, the
// environment has a broker URL that nothing listens on, and a made-up token.
const UNREACHABLE_BROKER_URL = 'http://127.0.0.1:1';
const FAKE_ENVIRONMENT_TOKEN = 'made-up-token-from-environment';
const FAKE_CONFIG_TOKEN = 'made-up-token-from-config';

// Resolved when this file loads, because these tests change directory
const BROKER_CONTRACTS_DIR = path.resolve('./broker-contracts');
const FUNCTION_CALLER_CONTRACT_PATH = path.resolve(
  './verifier-fixture-contracts/function-execution/function-caller-main.case.json',
);

const PUBLISHING_CONSUMER_NAME = 'publishing consumer';
const PUBLISHING_PROVIDER_NAME = 'publishing provider';

// The SHA is always the same, because everything in the commit is fixed
const COMMIT_DATE = '2024-01-01T00:00:00Z';
const COMMIT_SHA = '9a6b6f0f7cbdce3a65b89290149623c664755ca3';

// CASE_CONNECTOR_* and CASE_MAINTAINER_* don't configure the broker.
//
// CASE_changedContracts is kept so that the contract with the broker can be
// regenerated: ContractCase first reads the environment while a test is running.
const isCaseConfigVariable = (name: string) =>
  name.startsWith('CASE_') &&
  name !== 'CASE_changedContracts' &&
  !/^CASE_(CONNECTOR|MAINTAINER)_/.test(name);

const removeCaseConfigVariables = () => {
  Object.keys(process.env)
    .filter(isCaseConfigVariable)
    .forEach((name) => {
      delete process.env[name];
    });
};

const git = (cwd: string, ...args: string[]) =>
  execFileSync(
    'git',
    [
      ...['-c', 'user.name=test'],
      ...['-c', 'user.email=test@example.com'],
      ...args,
    ],
    {
      cwd,
      encoding: 'utf-8',
      env: {
        // When this runs in a git hook, git's own variables would point these
        // commands at this repository, instead of the temporary one
        ...Object.fromEntries(
          Object.entries(process.env).filter(
            ([name]) => !name.startsWith('GIT_'),
          ),
        ),
        // Ignore the developer's settings, such as commit signing. Git treats a
        // missing file as empty. It can't open the null device on Windows.
        GIT_CONFIG_GLOBAL: path.join(cwd, 'missing-global-gitconfig'),
        GIT_CONFIG_NOSYSTEM: '1',
        GIT_AUTHOR_DATE: COMMIT_DATE,
        GIT_COMMITTER_DATE: COMMIT_DATE,
      },
    },
  ).trim();

/** The interaction that publishes the contract from `makePublishTrigger` */
const publishInteraction = (authorization: string, version: string) =>
  willSendHttpRequest({
    request: {
      body: {
        branch: 'test-branch',
        contracts: [
          {
            consumerName: PUBLISHING_CONSUMER_NAME,
            // The published contract may have more in it than this
            content: encodedStringBase64(
              stringifiedJson({
                contractType: 'case::contract',
                description: {
                  consumerName: PUBLISHING_CONSUMER_NAME,
                  providerName: PUBLISHING_PROVIDER_NAME,
                },
              }),
            ),
            contentType: 'application/json',
            providerName: PUBLISHING_PROVIDER_NAME,
            specification: 'pact',
          },
        ],
        pacticipantName: PUBLISHING_CONSUMER_NAME,
        pacticipantVersionNumber: version,
        tags: [],
      },
      headers: { authorization },
      method: 'POST',
      path: '/contracts/publish',
    },
    response: { body: { notices: [] }, status: 200 },
  });

describe('contract broker', () => {
  let startingDirectory: string;
  let savedEnvironment: NodeJS.ProcessEnv;
  let tempDir: string;

  beforeAll(() => {
    startingDirectory = process.cwd();
    tempDir = fs.mkdtempSync(path.join(os.tmpdir(), 'case-broker-'));

    // The published version comes from the git repository in the current
    // directory. CI's checkout might have no tags, so we make our own.
    const repositoryDir = path.join(tempDir, 'repository');
    fs.mkdirSync(repositoryDir);
    git(repositoryDir, 'init', '--quiet', '--initial-branch=test-branch');
    git(
      repositoryDir,
      'commit',
      '--quiet',
      '--allow-empty',
      '-m',
      'test commit',
    );
    git(repositoryDir, 'tag', 'v1.2.3');
    process.chdir(repositoryDir);
  });

  afterAll(() => {
    process.chdir(startingDirectory);
    fs.rmSync(tempDir, { recursive: true, force: true });
  });

  beforeEach(() => {
    savedEnvironment = { ...process.env };
    removeCaseConfigVariables();
    process.env['CASE_BROKER_BASEURL'] = UNREACHABLE_BROKER_URL;
    process.env['CASE_BROKER_CI_TOKEN'] = FAKE_ENVIRONMENT_TOKEN;
  });

  afterEach(() => {
    removeCaseConfigVariables();
    Object.assign(process.env, savedEnvironment);
  });

  /** Makes a trigger that defines FN-CD-01 with `publish: 'ALWAYS'` */
  const makePublishTrigger =
    (config: Partial<ContractCaseConfig>) =>
    async (setup: HttpRequestConfig) => {
      const publishedContract = new ContractCaseDefiner({
        consumerName: PUBLISHING_CONSUMER_NAME,
        providerName: PUBLISHING_PROVIDER_NAME,
        contractDir: path.join(tempDir, 'defined-contracts'),
        changedContracts: 'OVERWRITE',
        testRunId: 'broker-tests',
        printResults: false,
        publish: 'ALWAYS',
        brokerBaseUrl: setup.mock.baseUrl,
        ...config,
      });
      await publishedContract.runInteraction(
        {
          definition: willCallFunction({
            arguments: [],
            returnValue: null,
            functionName: 'zeroArgs',
          }),
        },
        {
          trigger: async (innerSetup: FunctionExecutorConfig) =>
            innerSetup.getFunction(innerSetup.mock.functionHandle)(),
          testResponse: (result) => {
            expect(result).toBeNull();
          },
        },
      );
      return publishedContract.endRecord();
    };

  /**
   * Verifies the function caller contract (FN-IV-01), as it looks after it is
   * downloaded from a broker, from the default contractDir
   */
  const verifyDownloadedContract = async (
    resultsUrl: string,
    config: Partial<ContractCaseConfig>,
  ) => {
    fs.mkdirSync('case-contracts');
    try {
      fs.writeFileSync(
        path.join('case-contracts', 'downloaded.case.json'),
        JSON.stringify({
          ...JSON.parse(
            fs.readFileSync(FUNCTION_CALLER_CONTRACT_PATH, 'utf-8'),
          ),
          _links: { 'pb:publish-verification-results': { href: resultsUrl } },
        }),
      );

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
        ...config,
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
    } finally {
      fs.rmSync('case-contracts', { recursive: true, force: true });
    }
  };

  defineContract(
    {
      consumerName: 'ContractCase Vitest wrapper',
      providerName: 'Pact Broker',
      contractDir: BROKER_CONTRACTS_DIR,
      contractsToWrite: ['main'],
      publish: false,
    },
    (brokerContract) => {
      it('[BRK-01] publishes the contract, with brokerCiAccessToken as a bearer token', () =>
        brokerContract.runInteraction(
          {
            definition: publishInteraction(
              `Bearer ${FAKE_CONFIG_TOKEN}`,
              '1.2.3',
            ),
          },
          {
            trigger: makePublishTrigger({
              brokerCiAccessToken: FAKE_CONFIG_TOKEN,
              autoVersionFrom: 'TAG',
            }),
            testResponse: ({ consumerSlug }) => {
              expect(consumerSlug).toEqual('publishing-consumer');
            },
          },
        ));

      it('[BRK-02] publishes the contract, with brokerBasicAuth as basic auth', async () => {
        // A token takes precedence over basic auth, wherever the token comes from
        delete process.env['CASE_BROKER_CI_TOKEN'];
        const encodedCredentials = Buffer.from(
          'some-user:some:password',
        ).toString('base64');
        await brokerContract.runInteraction(
          {
            definition: publishInteraction(
              `Basic ${encodedCredentials}`,
              '1.2.3',
            ),
          },
          {
            trigger: makePublishTrigger({
              brokerBasicAuth: {
                username: 'some-user',
                password: 'some:password',
              },
              autoVersionFrom: 'TAG',
            }),
            testResponse: ({ consumerSlug }) => {
              expect(consumerSlug).toEqual('publishing-consumer');
            },
          },
        );
      });

      it("[BRK-03] publishes the git SHA as the version with autoVersionFrom 'GIT_SHA'", () =>
        brokerContract.runInteraction(
          {
            definition: publishInteraction(
              `Bearer ${FAKE_CONFIG_TOKEN}`,
              COMMIT_SHA,
            ),
          },
          {
            trigger: makePublishTrigger({
              brokerCiAccessToken: FAKE_CONFIG_TOKEN,
              autoVersionFrom: 'GIT_SHA',
            }),
            testResponse: ({ consumerSlug }) => {
              expect(consumerSlug).toEqual('publishing-consumer');
            },
          },
        ));

      it("[BRK-03] publishes the version from the git tag with autoVersionFrom 'TAG'", () =>
        brokerContract.runInteraction(
          {
            definition: publishInteraction(
              `Bearer ${FAKE_CONFIG_TOKEN}`,
              '1.2.3',
            ),
          },
          {
            trigger: makePublishTrigger({
              brokerCiAccessToken: FAKE_CONFIG_TOKEN,
              autoVersionFrom: 'TAG',
            }),
            testResponse: ({ consumerSlug }) => {
              expect(consumerSlug).toEqual('publishing-consumer');
            },
          },
        ));

      it('[BRK-05] publishes the verification result', () =>
        brokerContract.runInteraction(
          {
            definition: willSendHttpRequest({
              request: {
                body: {
                  branch: 'test-branch',
                  executionDate: anyString('2024-01-01T00:00:00.000Z'),
                  providerApplicationVersion: '1.2.3',
                  success: true,
                  tags: [],
                  verifiedByImplementation: 'ContractCase',
                  verifiedByVersion: anyString('1.0.0'),
                },
                headers: { authorization: `Bearer ${FAKE_CONFIG_TOKEN}` },
                method: 'POST',
                path: '/verification-results',
              },
              response: { body: {}, status: 201 },
            }),
          },
          {
            trigger: async (setup: HttpRequestConfig) =>
              verifyDownloadedContract(
                `${setup.mock.baseUrl}/verification-results`,
                {
                  publish: 'ALWAYS',
                  brokerBaseUrl: setup.mock.baseUrl,
                  brokerCiAccessToken: FAKE_CONFIG_TOKEN,
                },
              ),
            testResponse: (contracts) => {
              expect(
                contracts.flatMap(({ testHandles }) => testHandles),
              ).toHaveLength(3);
            },
          },
        ));
    },
  );

  // This doesn't call the broker, so there's no interaction in the contract. If
  // it did call the broker, it would fail, because the URL is unreachable.
  it('[BRK-04] verifies a downloaded contract from the default contractDir', async () => {
    const contracts = await verifyDownloadedContract(
      `${UNREACHABLE_BROKER_URL}/verification-results`,
      { publish: 'NEVER' },
    );

    expect(contracts.map(({ description }) => description)).toEqual([
      { consumerName: 'function caller', providerName: 'function execution' },
    ]);
    expect(contracts.flatMap(({ testHandles }) => testHandles)).toHaveLength(3);
  });
});
