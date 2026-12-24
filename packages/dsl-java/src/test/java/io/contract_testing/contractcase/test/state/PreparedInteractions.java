package io.contract_testing.contractcase.test.state;

import static org.assertj.core.api.Assertions.assertThat;

import io.contract_testing.contractcase.ContractVerifier;
import io.contract_testing.contractcase.configuration.ContractCaseConfig;

/**
 * Runs one interaction of a contract that has several, through prepared verification.
 */
final class PreparedInteractions {

  private PreparedInteractions() {
  }

  /**
   * Prepares the verification, and runs only the interaction whose name contains
   * <code>nameFragment</code>. Fails if that isn't exactly one interaction, so that a renamed
   * interaction can't silently turn the test into one that runs nothing.
   */
  static void runOnly(ContractVerifier verifier, ContractCaseConfig config, String nameFragment) {
    var handles = verifier.prepareVerification(config);
    var matching = handles.stream()
        .filter((handle) -> handle.testName().contains(nameFragment))
        .toList();
    assertThat(matching)
        .as("interactions with '%s' in their name, out of %s", nameFragment, handles)
        .hasSize(1);
    verifier.runPreparedTest(matching.get(0));
  }
}
