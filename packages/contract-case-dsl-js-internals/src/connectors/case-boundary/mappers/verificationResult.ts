import { BoundaryResult } from '@contract-case/case-connector/cjs';
import { mapSuccessWithAny } from './boundaryResultToJs.js';
import {
  ContractCaseCoreError,
  VerificationResult,
} from '../../../entities/index.js';

/** The core's name for the compatibility is `verificationResult` */
type CoreVerificationResult = Omit<VerificationResult, 'compatibility'> & {
  readonly verificationResult: VerificationResult['compatibility'];
};

export const mapVerificationResult = (
  result: BoundaryResult,
): VerificationResult => {
  const {
    contractPath,
    description,
    consumerSlug,
    providerSlug,
    metadata,
    verificationResult,
  } = mapSuccessWithAny<CoreVerificationResult>(result);

  if (
    verificationResult !== 'COMPATIBLE' &&
    verificationResult !== 'INCOMPATIBLE'
  ) {
    throw new ContractCaseCoreError(
      `Bug: The result of closing the verification had an unexpected verificationResult: ${verificationResult}`,
      'contract-case-dsl-js-internals',
    );
  }

  return {
    contractPath,
    description,
    consumerSlug,
    providerSlug,
    metadata,
    compatibility: verificationResult,
  };
};
