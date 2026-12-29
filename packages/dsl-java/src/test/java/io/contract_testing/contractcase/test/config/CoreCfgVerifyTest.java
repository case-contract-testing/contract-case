package io.contract_testing.contractcase.test.config;

import static io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureContractsDefineTest.FC_CONSUMER;
import static io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureContractsDefineTest.FC_PROVIDER;
import static io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureContractsDefineTest.VERIFIER_FIXTURE_CONTRACTS_DIR;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.contract_testing.contractcase.ContractVerifier;
import io.contract_testing.contractcase.VerificationResult;
import io.contract_testing.contractcase.configuration.ContractCaseConfig.ContractCaseConfigBuilder;
import io.contract_testing.contractcase.configuration.LogLevel;
import io.contract_testing.contractcase.configuration.PublishType;
import io.contract_testing.contractcase.exceptions.ContractCaseExpectationsNotMet;
import io.contract_testing.contractcase.test.function.verification.FunctionCallerFunctions;
import io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureFunctions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("CORE-CFG: configuration and lifecycle (verifier)")
public class CoreCfgVerifyTest {

  @Test
  @DisplayName("[CORE-CFG-04] config in the verifier's constructor")
  public void testConfigInConstructor() {
    var functions = new FunctionCallerFunctions();
    try (var verifierWithAllConfig = new ContractVerifier(
        functions.withStateHandlers(ContractCaseConfigBuilder.aContractCaseConfig())
            .consumerName("function caller")
            .providerName("function execution")
            //   .logLevel(LogLevel.MAINTAINER_DEBUG)
            .publish(PublishType.NEVER)
            .printResults(true)
            .throwOnFail(true)
            .build())) {
      functions.registerAll(verifierWithAllConfig);

      verifierWithAllConfig.runVerification();
    }
  }

  /**
   * Verifies the fixture contract with functions that return the wrong values, and
   * <code>throwOnFail: false</code>
   */
  private static ContractVerifier wronglyBehavingVerifier() {
    var verifier = new ContractVerifier(
        VerifierFixtureFunctions.withStateHandlers(ContractCaseConfigBuilder.aContractCaseConfig())
            .consumerName(FC_CONSUMER)
            .providerName(FC_PROVIDER)
            .contractDir(VERIFIER_FIXTURE_CONTRACTS_DIR)
            .publish(PublishType.NEVER)
            // Don't print logs or results, the failures are expected
            .logLevel(LogLevel.NONE)
            .printResults(false)
            .throwOnFail(false)
            .build());
    VerifierFixtureFunctions.registerWronglyBehaving(verifier);
    return verifier;
  }

  @Test
  @DisplayName("[CORE-CFG-05] doesn't throw with the constructor config alone")
  public void testConstructorConfigWithoutOverride() {
    try (var verifier = wronglyBehavingVerifier()) {
      assertThatCode(verifier::runVerification).doesNotThrowAnyException();
    }
  }

  @Test
  @DisplayName("[CORE-CFG-05] throws when throwOnFail is overridden per run")
  public void testPerRunConfigOverridesConstructorConfig() {
    try (var verifier = wronglyBehavingVerifier()) {
      assertThatThrownBy(() -> verifier.runVerification(
          ContractCaseConfigBuilder.aContractCaseConfig().throwOnFail(true).build()))
          .isInstanceOf(ContractCaseExpectationsNotMet.class);
    }
  }

  @Test
  @DisplayName("[CORE-CFG-08] throwOnFail: false doesn't throw, and the result is INCOMPATIBLE")
  public void testVerifyDoesntThrowAnErrorWithThrowOnFailFalse() {
    try (var verifier = wronglyBehavingVerifier()) {
      var contracts = verifier.prepareVerifications(
          ContractCaseConfigBuilder.aContractCaseConfig().build());

      assertThat(contracts).hasSize(1);
      var contract = contracts.get(0);
      contract.testHandles().forEach(verifier::runPreparedTest);
      assertThat(verifier.closePreparedVerification(contract).compatibility())
          .isEqualTo(VerificationResult.Compatibility.INCOMPATIBLE);
    }
  }

  @Test
  @DisplayName("[CORE-CFG-09] prepared verification and its result")
  public void testPreparedVerificationResult() {
    try (var functionCallerVerifier = new ContractVerifier(
        ContractCaseConfigBuilder.aContractCaseConfig()
            .consumerName("function caller")
            .providerName("function execution")
            .publish(PublishType.NEVER)
            .build())) {
      var functions = new FunctionCallerFunctions();
      functions.registerAll(functionCallerVerifier);

      var contractHandles = functionCallerVerifier.prepareVerifications(
          functions.withStateHandlers(ContractCaseConfigBuilder.aContractCaseConfig())
              //  .logLevel(LogLevel.MAINTAINER_DEBUG)
              .printResults(true)
              .throwOnFail(true)
              .build());

      assertThat(contractHandles).isNotEmpty();
      for (var contract : contractHandles) {
        contract.testHandles().forEach(functionCallerVerifier::runPreparedTest);
        var result = functionCallerVerifier.closePreparedVerification(contract);
        assertThat(result.consumerSlug()).isEqualTo("function-caller");
        assertThat(result.providerSlug()).isEqualTo("function-execution");
        assertThat(result.description().consumerName()).isEqualTo("function caller");
        assertThat(result.description().providerName())
            .isEqualTo("function execution");

        assertThat(result.contractPath()).isNotNull();
        assertThat(result.metadata().get("_case.version")).isNotNull();
        assertThat(result.compatibility()).isEqualTo(VerificationResult.Compatibility.COMPATIBLE);
      }
    }
  }
}
