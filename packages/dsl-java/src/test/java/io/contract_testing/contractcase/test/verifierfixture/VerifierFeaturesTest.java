package io.contract_testing.contractcase.test.verifierfixture;

import static io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureContractsDefineTest.CONTRACT_DIR;
import static io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureContractsDefineTest.FC_CONSUMER;
import static io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureContractsDefineTest.FC_INTERACTION_COUNT;
import static io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureContractsDefineTest.FC_PROVIDER;
import static io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureContractsDefineTest.FI_CONSUMER;
import static io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureContractsDefineTest.FI_PROVIDER;
import static io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureContractsDefineTest.OTHER_FC_CONSUMER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.contract_testing.contractcase.ContractVerifier;
import io.contract_testing.contractcase.VerificationResult;
import io.contract_testing.contractcase.configuration.ContractCaseConfig.ContractCaseConfigBuilder;
import io.contract_testing.contractcase.configuration.ContractDescription;
import io.contract_testing.contractcase.configuration.LogLevel;
import io.contract_testing.contractcase.configuration.PublishType;
import io.contract_testing.contractcase.exceptions.ContractCaseConfigurationError;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Verifier features, run against the fixture contracts written by
 * {@link VerifierFixtureContractsDefineTest}.
 */
public class VerifierFeaturesTest {

  private static final ObjectMapper mapper = new ObjectMapper();

  private ContractVerifier verifier;

  @BeforeEach
  void setUp() {
    verifier = new ContractVerifier(
        ContractCaseConfigBuilder.aContractCaseConfig()
            .consumerName(FC_CONSUMER)
            .providerName(FC_PROVIDER)
            .contractDir(CONTRACT_DIR)
            .publish(PublishType.NEVER)
            .build());
  }

  @AfterEach
  void tearDown() {
    verifier.close();
  }

  private void registerZeroArgs() {
    verifier.registerFunction("zeroArgs", () -> null);
  }

  private void registerConcatenate() {
    verifier.registerFunction("concatenate", (String s, String n) -> {
      try {
        return mapper.writeValueAsString(
            mapper.readValue(s, String.class) + mapper.readValue(n, Integer.class));
      } catch (JsonProcessingException e) {
        throw new RuntimeException("Unable to parse arguments", e);
      }
    });
  }

  /**
   * The connector requires a provider name, and filters the list by it. The directory has contracts
   * for two providers, so each call lists only one provider's contracts.
   */
  private static List<ContractDescription> availableContractsFor(String providerName) {
    try (var verifier = new ContractVerifier(
        ContractCaseConfigBuilder.aContractCaseConfig()
            .providerName(providerName)
            .contractDir(CONTRACT_DIR)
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
    registerZeroArgs();
    registerConcatenate();

    var contracts = verifier.prepareVerifications(
        ContractCaseConfigBuilder.aContractCaseConfig().throwOnFail(true).build());

    assertThat(contracts).hasSize(1);
    var contract = contracts.get(0);
    assertThat(contract.description()).isEqualTo(new ContractDescription(FC_CONSUMER, FC_PROVIDER));
    assertThat(contract.testHandles()).hasSize(FC_INTERACTION_COUNT);

    contract.testHandles().forEach(verifier::runPreparedTest);
    assertThat(verifier.closePreparedVerification(contract).compatibility())
        .isEqualTo(VerificationResult.Compatibility.COMPATIBLE);
  }

  @Test
  @DisplayName("[FN-IV-02] a function that isn't registered fails with MISSING_REGISTERED_FUNCTION")
  void functionNotRegistered() {
    registerZeroArgs();
    // concatenate is deliberately not registered

    assertThatThrownBy(() -> verifier.runVerification(
        ContractCaseConfigBuilder.aContractCaseConfig()
            // Don't print logs or results, the failure is expected
            .logLevel(LogLevel.NONE)
            .printResults(false)
            .throwOnFail(true)
            .build()))
        .isInstanceOf(ContractCaseConfigurationError.class)
        .satisfies((e) -> assertThat(((ContractCaseConfigurationError) e).getErrorCode())
            .isEqualTo("MISSING_REGISTERED_FUNCTION"));
  }
}
