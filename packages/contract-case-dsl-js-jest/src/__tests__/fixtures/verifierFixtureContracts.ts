import type {
  ContractCaseVerifierConfig,
  ContractVerifier,
  StateHandlers,
} from '../../index.js';

// These contracts are committed fixtures, so that these tests don't depend on
// the function caller suites. They are written by
// index.fix.define.spec.ts.
export const VERIFIER_FIXTURE_CONTRACTS_DIR = './verifier-fixture-contracts';

export const FC_CONSUMER = 'function caller';
export const FC_PROVIDER = 'function execution';
// Another consumer of the same provider
export const OTHER_FC_CONSUMER = 'other function caller';
export const FI_CONSUMER = 'function execution';
export const FI_PROVIDER = 'function definer';

// The number of interactions in the fixture function caller contract
export const FC_INTERACTION_COUNT = 3;

export const fcVerifierConfig: ContractCaseVerifierConfig = {
  contractDir: VERIFIER_FIXTURE_CONTRACTS_DIR,
  consumerName: FC_CONSUMER,
  providerName: FC_PROVIDER,
  publish: false,
  // Don't print logs or results, otherwise expected failures pollute the
  // test output
  logLevel: 'none',
  printResults: false,
};

export const fcStateHandlers = (): StateHandlers => {
  const store = new Map<string, string>();
  return {
    'The map is not null': () => {
      store.clear();
    },
    "The key 'foo' is set to 'bar'": () => {
      store.set('foo', 'bar');
    },
  };
};

export const registerFcFunctions = (
  verifier: ContractVerifier,
  { skip = [] }: { skip?: string[] } = {},
): void => {
  const functions: Record<string, (...args: unknown[]) => unknown> = {
    zeroArgs: () => null,
    concatenate: (a, b) => `${a}${b}`,
    keyValueStore: (key) => (key === 'foo' ? 'bar' : undefined),
  };
  Object.entries(functions)
    .filter(([name]) => !skip.includes(name))
    .forEach(([name, fn]) => verifier.registerFunction(name, fn));
};

export const registerWronglyBehavingFcFunctions = (
  verifier: ContractVerifier,
): void => {
  verifier.registerFunction('zeroArgs', () => 'not null');
  verifier.registerFunction('concatenate', () => 'not the concatenation');
  verifier.registerFunction('keyValueStore', () => 'not bar');
};
