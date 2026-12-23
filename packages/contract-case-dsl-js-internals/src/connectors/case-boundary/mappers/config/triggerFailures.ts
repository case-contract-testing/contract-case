import {
  BoundaryFailure,
  BoundaryFailureKindConstants,
} from '@contract-case/case-connector/cjs';
import { isErrorLike } from './isErrorLike.js';

const errorCodeOf = (error: Error): string =>
  'contractCaseErrorCode' in error &&
  typeof error.contractCaseErrorCode === 'string'
    ? error.contractCaseErrorCode
    : 'UNDOCUMENTED';

const makeFailure =
  (kind: string) =>
  (thrown: unknown): BoundaryFailure => {
    // Javascript allows any value to be thrown
    const error = isErrorLike(thrown) ? thrown : new Error(String(thrown));

    return new BoundaryFailure(
      kind,
      error.message,
      '',
      error.stack ?? '',
      errorCodeOf(error),
    );
  };

/** The user's trigger failed when it wasn't expected to */
export const makeTriggerFailure = makeFailure(
  BoundaryFailureKindConstants.CASE_TRIGGER_ERROR,
);

/** The user's `testResponse` or `testErrorResponse` function failed */
export const makeVerifyFailure = makeFailure(
  BoundaryFailureKindConstants.CASE_VERIFY_RETURN_ERROR,
);
