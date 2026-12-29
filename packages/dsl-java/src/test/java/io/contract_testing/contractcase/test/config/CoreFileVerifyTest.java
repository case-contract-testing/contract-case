package io.contract_testing.contractcase.test.config;

import static io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureContractsDefineTest.FC_CONSUMER;
import static io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureContractsDefineTest.FC_INTERACTION_COUNT;
import static io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureContractsDefineTest.FC_PROVIDER;
import static io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureContractsDefineTest.FI_CONSUMER;
import static io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureContractsDefineTest.FI_PROVIDER;
import static io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureContractsDefineTest.OTHER_FC_CONSUMER;
import static io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureContractsDefineTest.VERIFIER_FIXTURE_CONTRACTS_DIR;
import static org.assertj.core.api.Assertions.assertThat;

import io.contract_testing.contractcase.ContractVerifier;
import io.contract_testing.contractcase.VerificationResult;
import io.contract_testing.contractcase.configuration.ContractCaseConfig.ContractCaseConfigBuilder;
import io.contract_testing.contractcase.configuration.ContractDescription;
import io.contract_testing.contractcase.configuration.PublishType;
import io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureContractsDefineTest;
import io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureFunctions;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Which contracts the verifier finds. This uses the fixture contracts written by
 * {@link VerifierFixtureContractsDefineTest}.
 */
@DisplayName("CORE-FILE: finding contracts to verify")
public class CoreFileVerifyTest {

  private ContractVerifier verifier;

  @BeforeEach
  void setUp() {
    verifier = new ContractVerifier(
        ContractCaseConfigBuilder.aContractCaseConfig()
            .consumerName(FC_CONSUMER)
            .providerName(FC_PROVIDER)
            .contractDir(VERIFIER_FIXTURE_CONTRACTS_DIR)
            .publish(PublishType.NEVER)
            .build());
  }

  @AfterEach
  void tearDown() {
    verifier.close();
  }

  /**
   * The connector requires a provider name, and filters the list by it. The directory has contracts
   * for two providers, so each call lists only one provider's contracts.
   */
  private static List<ContractDescription> availableContractsFor(String providerName) {
    try (var verifier = new ContractVerifier(
        ContractCaseConfigBuilder.aContractCaseConfig()
            .providerName(providerName)
            .contractDir(VERIFIER_FIXTURE_CONTRACTS_DIR)
            .publish(PublishType.NEVER)
            .build())) {
      return verifier.availableContractDescriptions();
    }
  }

  @Test
  @DisplayName("[CORE-FILE-08] availableContractDescriptions lists only the provider's contracts")
  void listsAvailableContracts() {
    assertThat(availableContractsFor(FC_PROVIDER)).containsExactlyInAnyOrder(
        new ContractDescription(FC_CONSUMER, FC_PROVIDER),
        new ContractDescription(OTHER_FC_CONSUMER, FC_PROVIDER));
    assertThat(availableContractsFor(FI_PROVIDER)).containsExactly(
        new ContractDescription(FI_CONSUMER, FI_PROVIDER));
  }

  @Test
  @DisplayName("[CORE-FILE-09] filtering by consumer and provider name runs only that contract")
  void filtersByConsumerAndProvider() {
    VerifierFixtureFunctions.registerAll(verifier);

    var contracts = verifier.prepareVerifications(
        VerifierFixtureFunctions.withStateHandlers(ContractCaseConfigBuilder.aContractCaseConfig())
            .throwOnFail(true)
            .build());

    assertThat(contracts).hasSize(1);
    var contract = contracts.get(0);
    assertThat(contract.description()).isEqualTo(new ContractDescription(FC_CONSUMER, FC_PROVIDER));
    assertThat(contract.testHandles()).hasSize(FC_INTERACTION_COUNT);

    contract.testHandles().forEach(verifier::runPreparedTest);
    assertThat(verifier.closePreparedVerification(contract).compatibility())
        .isEqualTo(VerificationResult.Compatibility.COMPATIBLE);
  }
}
