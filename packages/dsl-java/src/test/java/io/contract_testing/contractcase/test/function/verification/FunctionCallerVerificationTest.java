package io.contract_testing.contractcase.test.function.verification;


import static org.assertj.core.api.Assertions.assertThat;

import io.contract_testing.contractcase.ContractVerifier;
import io.contract_testing.contractcase.VerificationResult;
import io.contract_testing.contractcase.configuration.ContractCaseConfig.ContractCaseConfigBuilder;
import io.contract_testing.contractcase.configuration.PublishType;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

public class FunctionCallerVerificationTest {

  private static final ContractVerifier verifier = new ContractVerifier(
      ContractCaseConfigBuilder.aContractCaseConfig()
          .consumerName("Java Function Caller Example")
          .providerName("Java Function Implementer Example")
          .publish(PublishType.NEVER)
          .build());

  @Test
  @DisplayName("[VER-03] prepared verification and its result")
  public void testVerify() {
    var functions = new FunctionCallerFunctions();
    functions.registerAll(verifier);

    var contractHandles = verifier.prepareVerifications(
        functions.withStateHandlers(ContractCaseConfigBuilder.aContractCaseConfig())
            //  .logLevel(LogLevel.MAINTAINER_DEBUG)
            .printResults(true)
            .throwOnFail(true)
            .build());

    assertThat(contractHandles).isNotEmpty();
    for (var contract : contractHandles) {
      contract.testHandles().forEach(verifier::runPreparedTest);
      var result = verifier.closePreparedVerification(contract);
      assertThat(result.consumerSlug()).isEqualTo("java-function-caller-example");
      assertThat(result.providerSlug()).isEqualTo("java-function-implementer-example");
      assertThat(result.description().consumerName()).isEqualTo("Java Function Caller Example");
      assertThat(result.description().providerName())
          .isEqualTo("Java Function Implementer Example");

      assertThat(result.contractPath()).isNotNull();
      assertThat(result.metadata().get("_case.version")).isNotNull();
      assertThat(result.compatibility()).isEqualTo(VerificationResult.Compatibility.COMPATIBLE);
    }
  }

  @AfterAll
  static void after() {
    verifier.close();
  }
}
