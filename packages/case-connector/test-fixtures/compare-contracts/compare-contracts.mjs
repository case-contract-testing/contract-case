#!/usr/bin/env node
/**
 * Checks that a wrapper writes the same contracts as the reference wrapper
 * (Jest). See "The same contracts in every language" in
 * docs/maintainers/DslTestSpec.md, and the README in this directory.
 *
 * Usage: compare-contracts.mjs <reference package dir> <actual package dir> [--allow=<gap>]...
 */
import * as fs from 'node:fs';
import * as path from 'node:path';

/** In each wrapper's package. These have the same file name in every wrapper. */
const CONTRACT_PATHS = [
  'case-contracts/function-definer/function-execution-main.case.json',
  'case-contracts/function-execution/function-caller-main.case.json',
  'case-contracts/http-request-provider/http-request-consumer-main.case.json',
  'case-contracts/http-response-provider/http-response-consumer-main.case.json',
  'case-contracts/plugin-fixture-provider/plugin-fixture-consumer-main.case.json',
  'case-contracts/repeated-state-implementer/repeated-state-caller-main.case.json',
  // The spec's FIX group
  'verifier-fixture-contracts/function-definer/function-execution-main.case.json',
  'verifier-fixture-contracts/function-execution/function-caller-main.case.json',
  'verifier-fixture-contracts/function-execution/other-function-caller-main.case.json',
  'single-case-contracts/FN-IV-03/function-execution/function-caller-main.case.json',
  'single-case-contracts/HTTP-SV-02/http-response-provider/http-response-consumer-main.case.json',
];

/**
 * In each wrapper's package. This has one contract. Its consumer is the wrapper
 * that wrote it, so its file name is different in every wrapper.
 */
const BROKER_CONTRACT_DIR = 'broker-contracts/pact-broker';

/** The spec's table of error classes. Their names are idiom, not behaviour. */
const ERROR_CLASS_NAMES = [
  { reference: 'CustomError', others: ['CustomException'] },
  {
    reference: 'ErrorWithInternals',
    others: ['ErrorWithInternalsException'],
  },
];

const isObject = (value) =>
  typeof value === 'object' && value !== null && !Array.isArray(value);

/** Rebuilds a JSON value bottom-up, with every object and string mapped */
const mapJson = (value, onObject, onString) => {
  if (typeof value === 'string') return onString(value);
  if (Array.isArray(value)) {
    return value.map((item) => mapJson(item, onObject, onString));
  }
  if (isObject(value)) {
    return onObject(
      Object.fromEntries(
        Object.entries(value).map(([key, child]) => [
          onString(key),
          mapJson(child, onObject, onString),
        ]),
      ),
    );
  }
  return value;
};

const errorClassNamesToReference = (text) =>
  ERROR_CLASS_NAMES.reduce(
    (current, { reference, others }) =>
      others.reduce(
        (acc, other) =>
          acc.replace(new RegExp(`\\b${other}\\b`, 'g'), reference),
        current,
      ),
    text,
  );

/**
 * Known gaps between the wrappers, tracked in DslTestChecklist.md. Each one
 * rewrites the reference's form to the other wrapper's. An allowance that
 * changes nothing is an error, so that it's removed when the gap is closed.
 */
const KNOWN_GAPS = {
  // JS writes anyInteger as And(Integer, MatchNumber)
  'any-integer': {
    onObject: (value) => {
      const children = value['_case:matcher:children'];
      if (
        value['_case:matcher:type'] !== '_case:And' ||
        children?.length !== 2 ||
        children[0]['_case:matcher:type'] !== '_case:Integer' ||
        children[1]['_case:matcher:type'] !== '_case:MatchNumber' ||
        children[0]['_case:matcher:example'] !==
          children[1]['_case:matcher:example']
      ) {
        return value;
      }
      return { ...children[0], '_case:context:matchBy': 'type' };
    },
    onString: (text) => text.replace(/\b\d+ \/ <any number>/g, '<any integer>'),
  },
  // JS writes an example for httpStatusCode, and what it resolves to
  'http-status-code': {
    onObject: (value) => {
      if (value['_case:matcher:type'] !== '_case:HttpStatusCode') return value;
      const {
        '_case:matcher:example': _example,
        '_case:matcher:resolvesTo': _resolvesTo,
        ...rest
      } = value;
      return rest;
    },
    onString: (text) => text,
  },
};

const differences = (reference, actual, location = '') => {
  if (Array.isArray(reference) && Array.isArray(actual)) {
    return Array.from(
      { length: Math.max(reference.length, actual.length) },
      (_, i) => differences(reference[i], actual[i], `${location}[${i}]`),
    ).flat();
  }
  if (isObject(reference) && isObject(actual)) {
    return [...new Set([...Object.keys(reference), ...Object.keys(actual)])]
      .sort()
      .flatMap((key) =>
        differences(reference[key], actual[key], `${location}/${key}`),
      );
  }
  return reference === actual
    ? []
    : [
        `${location}\n    reference: ${JSON.stringify(reference)}\n    actual:    ${JSON.stringify(actual)}`,
      ];
};

const readContract = (contractPath) => {
  const contract = JSON.parse(fs.readFileSync(contractPath, 'utf-8'));
  // The hash depends on the order of the keys, which JSON says is meaningless
  delete contract.metadata._case.hash;
  return contract;
};

const findBrokerContractPaths = (packageDir) => {
  const brokerContractDir = path.join(packageDir, BROKER_CONTRACT_DIR);
  if (!fs.existsSync(brokerContractDir)) return [];
  return fs
    .readdirSync(brokerContractDir)
    .filter((fileName) => fileName.endsWith('.case.json'))
    .map((fileName) => path.join(brokerContractDir, fileName));
};

const readBrokerContract = (packageDir) => {
  const [brokerContractPath] = findBrokerContractPaths(packageDir);
  const brokerContract = readContract(brokerContractPath);
  // The only difference between the wrappers: this names the wrapper
  delete brokerContract.description.consumerName;
  return brokerContract;
};

/** Checks that a package has every contract, and only one with the broker */
const contractFileProblems = (packageDir) => {
  const brokerContractPaths = findBrokerContractPaths(packageDir);
  return CONTRACT_PATHS.map((contractPath) =>
    path.join(packageDir, contractPath),
  )
    .filter((contractPath) => !fs.existsSync(contractPath))
    .map((contractPath) => `${contractPath} is missing`)
    .concat(
      brokerContractPaths.length === 1
        ? []
        : `${path.join(packageDir, BROKER_CONTRACT_DIR)} must have exactly one contract, but it has ${brokerContractPaths.length}: [${brokerContractPaths.map((contractPath) => path.basename(contractPath)).join(', ')}]`,
    );
};

const [referencePackageDir, actualPackageDir, ...flags] = process.argv.slice(2);
const allowed = flags.map((flag) => /^--allow=(.*)$/.exec(flag)?.[1]);
if (
  !referencePackageDir ||
  !actualPackageDir ||
  allowed.some((gap) => !KNOWN_GAPS[gap])
) {
  process.stderr.write(
    `Usage: compare-contracts.mjs <reference package dir> <actual package dir> [--allow=<${Object.keys(KNOWN_GAPS).join('|')}>]...\n`,
  );
  process.exit(2);
}

const missingOrExtraContracts = [referencePackageDir, actualPackageDir].flatMap(
  contractFileProblems,
);
if (missingOrExtraContracts.length > 0) {
  process.stderr.write(
    `Missing or extra contracts:\n\n${missingOrExtraContracts.join('\n')}\n`,
  );
  process.exit(1);
}

const usedAllowances = new Set();
const allowKnownGaps = (contract) =>
  allowed.reduce((current, gap) => {
    const { onObject, onString } = KNOWN_GAPS[gap];
    const next = mapJson(current, onObject, onString);
    if (JSON.stringify(next) !== JSON.stringify(current)) {
      usedAllowances.add(gap);
    }
    return next;
  }, contract);

const compareContracts = (contractName, referenceContract, actualContract) =>
  differences(
    allowKnownGaps(referenceContract),
    mapJson(actualContract, (value) => value, errorClassNamesToReference),
  ).map((difference) => `${contractName}: ${difference}`);

const problems = [
  ...CONTRACT_PATHS.flatMap((contractPath) =>
    compareContracts(
      contractPath,
      readContract(path.join(referencePackageDir, contractPath)),
      readContract(path.join(actualPackageDir, contractPath)),
    ),
  ),
  ...compareContracts(
    BROKER_CONTRACT_DIR,
    readBrokerContract(referencePackageDir),
    readBrokerContract(actualPackageDir),
  ),
  ...allowed
    .filter((gap) => !usedAllowances.has(gap))
    .map((gap) => `--allow=${gap} isn't needed any more, so remove it`),
];

if (problems.length > 0) {
  process.stderr.write(
    `${problems.length} difference(s) from the reference contracts:\n\n${problems.join('\n')}\n`,
  );
  process.exit(1);
}
process.stdout.write(
  `${CONTRACT_PATHS.length + 1} contracts are the same as the reference contracts\n`,
);
