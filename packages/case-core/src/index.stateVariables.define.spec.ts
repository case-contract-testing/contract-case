/* eslint-disable jest/expect-expect */
import * as fs from 'node:fs';
import {
  interactions,
  matchers,
  states,
} from '@contract-case/case-definition-dsl';
import { defineContractNoTeardown } from './__tests__/jest/jest';

const FILENAME = `case-contracts/temp-state-variables.case.json`;
const ECHO_HANDLE = 'ECHO';

describe('state variables given as plain values', () => {
  beforeAll(() => {
    fs.rmSync(FILENAME, { force: true });
  });

  defineContractNoTeardown(
    {
      consumerName: 'state variables',
      providerName: 'echo function',
      config: {
        printResults: false,
        logLevel: 'none',
        contractFilename: FILENAME,
      },
    },
    (contract) => {
      beforeAll(() => {
        contract.registerFunction(ECHO_HANDLE, async (value: unknown) => ({
          success: JSON.stringify(value),
        }));
      });

      const defineWith = (contractValue: unknown, handlerValue: string) =>
        contract.runInteraction({
          states: [
            new states.InStateWithVariables('A user exists', {
              userId: contractValue,
            }),
          ],
          definition: new interactions.functions.WillReceiveFunctionCall({
            arguments: [new matchers.convenience.StateVariable('userId')],
            returnValue: new matchers.convenience.StateVariable('userId'),
            functionName: ECHO_HANDLE,
          }),
          stateHandlers: { 'A user exists': () => ({ userId: handlerValue }) },
        });

      it('lets a state handler return a different value of the same type', () =>
        defineWith('123', '456'));

      it('fails if the state handler returns a different type', () =>
        expect(defineWith(123, '456')).rejects.toThrow(
          /did not return the expected variables/,
        ));

      it('still matches exactly if the variable is an exact matcher', () =>
        expect(
          defineWith(new matchers.modifiers.ExactlyLike('123'), '456'),
        ).rejects.toThrow(/did not return the expected variables/));
    },
  );
});
