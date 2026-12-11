package io.contract_testing.contractcase.test.function.verification;

import io.contract_testing.contractcase.ContractVerifier;
import io.contract_testing.contractcase.configuration.ContractCaseConfig.ContractCaseConfigBuilder;
import io.contract_testing.contractcase.configuration.PublishType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

public class FunctionCallerVerificationEmptyConfigTest {

  @Test
  @DisplayName("[VER-02] config in the verifier's constructor")
  public void testVerifyRunsGlobalStateHandlers() {
    var functions = new FunctionCallerFunctions();
    try (ContractVerifier verifier = new ContractVerifier(
        functions.withStateHandlers(ContractCaseConfigBuilder.aContractCaseConfig())
            .consumerName("Java Function Caller Example")
            .providerName("Java Function Implementer Example")
            //   .logLevel(LogLevel.MAINTAINER_DEBUG)
            .publish(PublishType.NEVER)
            .printResults(true)
            .throwOnFail(true)
            .build())) {
      functions.registerAll(verifier);

      verifier.runVerification();
    }
  }
}
