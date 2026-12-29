package io.contract_testing.contractcase.test.state;

import static io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureContractsDefineTest.FC_CONSUMER;
import static io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureContractsDefineTest.FC_PROVIDER;
import static io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureContractsDefineTest.VERIFIER_FIXTURE_CONTRACTS_DIR;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.contract_testing.contractcase.ContractVerifier;
import io.contract_testing.contractcase.configuration.ContractCaseConfig.ContractCaseConfigBuilder;
import io.contract_testing.contractcase.configuration.LogLevel;
import io.contract_testing.contractcase.configuration.PublishType;
import io.contract_testing.contractcase.configuration.StateHandler;
import io.contract_testing.contractcase.exceptions.ContractCaseConfigurationError;
import io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureFunctions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("CORE-STATE: state handlers (verifier)")
public class CoreStateVerifyTest {

  private final ContractVerifier contract = new ContractVerifier(ContractCaseConfigBuilder.aContractCaseConfig()
      .consumerName("repeated state caller")
      .providerName("repeated state implementer")
      .publish(PublishType.NEVER)
      .build());

  Integer value = 0;

  @Test
  @DisplayName("[CORE-STATE-13] many states don't interfere (verifier)")
  public void testVerifyRepeatedStates() {
    contract.registerFunction("getValue", () -> {
      return "" + value;
    });

    ContractCaseConfigBuilder builder= ContractCaseConfigBuilder.aContractCaseConfig()
        //  .logLevel(LogLevel.MAINTAINER_DEBUG)
        .printResults(true)
        .throwOnFail(true);

    for(int i =0 ; i < 23; i++) {
      final int finValue = i;
      builder.stateHandler("The value is " + i, StateHandler.setupFunction(() -> {
        value = finValue;
      }));
    }


    contract.runVerification(builder.build());

  }

  @Test
  @DisplayName("[CORE-STATE-14] many states don't interfere (verifier), prepared")
  public void testVerifyPrepared() {
    contract.registerFunction("getValue", () -> {
      return "" + value;
    });

    ContractCaseConfigBuilder builder = ContractCaseConfigBuilder.aContractCaseConfig()
        //  .logLevel(LogLevel.MAINTAINER_DEBUG)
        .printResults(true)
        .throwOnFail(true);

    for (int i = 0; i < 23; i++) {
      final int finValue = i;
      builder.stateHandler("The value is " + i, StateHandler.setupFunction(() -> {
        value = finValue;
      }));
    }

    var tests = contract.prepareVerification(builder.build());
    for (var test: tests) {
      contract.runPreparedTest(test);
    }
  }

  @Test
  @DisplayName("[CORE-STATE-16] missing state handlers")
  public void testVerifyThrowsAnErrorWithMissingStateHandlers() {
    try (var verifier = new ContractVerifier(ContractCaseConfigBuilder.aContractCaseConfig()
        .consumerName(FC_CONSUMER)
        .providerName(FC_PROVIDER)
        .publish(PublishType.NEVER)
        // Don't print logs or results, the failure is expected
        .logLevel(LogLevel.NONE)
        .printResults(false)
        .contractDir(VERIFIER_FIXTURE_CONTRACTS_DIR)
        .build())) {
      VerifierFixtureFunctions.registerAll(verifier);

      var error = assertThrows(
          ContractCaseConfigurationError.class,
          () -> verifier.runVerification(
              ContractCaseConfigBuilder.aContractCaseConfig().throwOnFail(true).build()));
      assertThat(error.getErrorCode()).isEqualTo("MISSING_STATE_HANDLER");
    }
  }

  @AfterEach
  void after() {
    contract.close();
  }
}
