import { execFileSync } from 'node:child_process';
import * as path from 'node:path';

import { describe, expect, it } from 'vitest';

const COMPARE_CONTRACTS_SCRIPT_PATH = path.resolve(
  '../case-connector/test-fixtures/compare-contracts/compare-contracts.mjs',
);
const REFERENCE_PACKAGE_DIR = path.resolve('../contract-case-dsl-js-jest');

describe('the same contracts in every language', () => {
  it('writes the same contracts as Jest', () => {
    // If they differ, this throws an error that lists the differences
    const output = execFileSync(
      process.execPath,
      [COMPARE_CONTRACTS_SCRIPT_PATH, REFERENCE_PACKAGE_DIR, path.resolve('.')],
      { encoding: 'utf-8' },
    );
    expect(output).toContain('are the same as the reference contracts');
  });
});
