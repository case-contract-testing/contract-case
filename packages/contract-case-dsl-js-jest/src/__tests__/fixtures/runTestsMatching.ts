import type { ContractVerifier, VerificationTestHandle } from '../../index.js';

/**
 * Prepares a verification, and runs only the tests whose name contains
 * `nameFragment`. There can be more than one contract to verify (eg the main and
 * hash contracts), so this runs the test once for each contract that has it.
 *
 * The verification is never closed, because the other tests are still pending.
 *
 * @param verifier - the verifier to prepare the tests with
 * @param nameFragment - must match exactly one test in at least one contract, and
 * must not match more than one test in any contract
 * @param afterEachTest - called after each matching test passes
 */
export const runTestsMatching = async (
  verifier: ContractVerifier,
  nameFragment: string,
  afterEachTest: () => void,
): Promise<void> => {
  const allTests = verifier
    .prepareVerificationTests()
    .map(({ testHandles }) => testHandles);
  const matchingTests = allTests.map((testHandles) =>
    testHandles.filter(({ testName }) => testName.includes(nameFragment)),
  );

  if (
    matchingTests.flat().length === 0 ||
    matchingTests.some((tests) => tests.length > 1)
  ) {
    throw new Error(
      `Expected '${nameFragment}' to match one test per contract, but it matched [${matchingTests
        .map((tests) => tests.length)
        .join(', ')}]. The tests were:\n${allTests
        .flat()
        .map(({ testName }) => testName)
        .join('\n')}`,
    );
  }

  await matchingTests
    .flat()
    .reduce(
      (previous: Promise<void>, test: VerificationTestHandle) =>
        previous.then(() => verifier.runPreparedTest(test)).then(afterEachTest),
      Promise.resolve(),
    );
};
