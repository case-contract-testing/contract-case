import { describe, it, expect } from 'vitest';
import { verifyContract } from './boundaries/vitest/vitest.js';
import { ContractVerifier } from './index.js';
import type { StateHandlers } from './index.js';

const VALUES = Array.from({ length: 23 }, (_, n) => n);

const verifierConfig = {
  providerName: 'repeated state implementer',
  // The repeated state contract isn't published to the broker, so it isn't
  // in the downloaded temp-contracts dir. Verify against the contract
  // written locally by the define spec.
  contractDir: './case-contracts',
  publish: false,
  throwOnFail: true,
} as const;

/**
 * Makes the 23 `The value is <n>` state handlers, which set the value
 * that `getValue` returns
 */
const makeSystemUnderTest = () => {
  let value = -1;
  const stateHandlers: StateHandlers = Object.fromEntries(
    VALUES.map((n) => [
      `The value is ${n}`,
      () => {
        value = n;
      },
    ]),
  );
  return { stateHandlers, getValue: () => value };
};

describe('[CORE-STATE-13] verifying many states', () => {
  const { stateHandlers, getValue } = makeSystemUnderTest();
  // The verifyContract harness prepares the verification, runs each prepared
  // test as its own test, and then closes the verification
  verifyContract({ ...verifierConfig, stateHandlers }, (verifier) => {
    verifier.registerFunction('getValue', getValue);
  });
});

describe('[CORE-STATE-14] verifying many states, via prepared verification', () => {
  it('[CORE-STATE-14] passes', async () => {
    const { stateHandlers, getValue } = makeSystemUnderTest();
    const verifier = new ContractVerifier({ ...verifierConfig, stateHandlers });
    verifier.registerFunction('getValue', getValue);

    const contracts = verifier.prepareVerificationTests();
    expect(contracts.length).toBeGreaterThan(0);

    // The prepared tests must run in order, one at a time
    await contracts.reduce(
      (previousContract, contract) =>
        previousContract
          .then(() =>
            contract.testHandles.reduce(
              (previousTest, test) =>
                previousTest.then(() => verifier.runPreparedTest(test)),
              Promise.resolve(),
            ),
          )
          .then(async () => {
            await verifier.closePreparedVerification(contract.contractIndex);
          }),
      Promise.resolve(),
    );
  });
});
