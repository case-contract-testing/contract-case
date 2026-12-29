package io.contract_testing.contractcase.test.state;

import static org.assertj.core.api.Assertions.assertThat;

import io.contract_testing.contractcase.ContractVerifier;
import io.contract_testing.contractcase.VerificationResult.Compatibility;
import io.contract_testing.contractcase.configuration.ContractCaseConfig.ContractCaseConfigBuilder;

/**
 * Verifies a contract from <code>single-case-contracts/</code>, which has one interaction.
 */
public final class WholeContract {

  private WholeContract() {
  }

  /**
   * Prepares the verification, runs every prepared test, and closes the verification. Fails if
   * there isn't exactly one contract with one interaction, or if the contract doesn't pass.
   */
  public static void verify(ContractVerifier verifier) {
    var contracts = verifier.prepareVerifications(
        ContractCaseConfigBuilder.aContractCaseConfig().build());
    assertThat(contracts).hasSize(1);
    var contract = contracts.get(0);
    assertThat(contract.testHandles()).hasSize(1);

    contract.testHandles().forEach(verifier::runPreparedTest);
    assertThat(verifier.closePreparedVerification(contract).compatibility())
        .isEqualTo(Compatibility.COMPATIBLE);
  }
}
