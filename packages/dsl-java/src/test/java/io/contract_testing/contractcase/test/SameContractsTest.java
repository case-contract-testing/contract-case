package io.contract_testing.contractcase.test;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Compares the contracts that this wrapper writes with the reference contracts, which are Jest's.
 * The script (and its README) are in
 * <code>packages/case-connector/test-fixtures/compare-contracts</code>.
 */
class SameContractsTest {

  private static final Path COMPARE_CONTRACTS_SCRIPT_PATH = Path.of(
      "..", "case-connector", "test-fixtures", "compare-contracts", "compare-contracts.mjs");

  private static final Path REFERENCE_PACKAGE_DIR = Path.of("..", "contract-case-dsl-js-jest");

  @Test
  @DisplayName("writes the same contracts as Jest, apart from the known gaps")
  void writesTheSameContracts() throws IOException, InterruptedException {
    // The allowed gaps are G19 and G20 in docs/maintainers/DslTestChecklist.md
    var process = new ProcessBuilder(
        "node", COMPARE_CONTRACTS_SCRIPT_PATH.toString(), REFERENCE_PACKAGE_DIR.toString(), ".",
        "--allow=any-integer", "--allow=http-status-code")
        .redirectErrorStream(true)
        .start();
    var output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);

    assertThat(process.waitFor()).as(output).isZero();
  }
}
