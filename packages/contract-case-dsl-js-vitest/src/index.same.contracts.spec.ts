import { execFileSync } from 'node:child_process';
import * as path from 'node:path';

import { describe, expect, it } from 'vitest';

const COMPARE_CONTRACTS = path.resolve(
  '../case-connector/test-fixtures/compare-contracts/compare-contracts.mjs',
);
const REFERENCE_CONTRACTS = path.resolve(
  '../contract-case-dsl-js-jest/case-contracts',
);

describe('the same contracts in every language', () => {
  it('writes the same contracts as Jest', () => {
    // If they differ, this throws an error that lists the differences
    const output = execFileSync(
      process.execPath,
      [
        COMPARE_CONTRACTS,
        REFERENCE_CONTRACTS,
        path.resolve('./case-contracts'),
      ],
      { encoding: 'utf-8' },
    );
    expect(output).toContain('are the same as the reference contracts');
  });
});
