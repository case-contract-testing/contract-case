package io.contract_testing.contractcase.test.function.verification;

import io.contract_testing.contractcase.ContractVerifier;
import io.contract_testing.contractcase.configuration.ContractCaseConfig.ContractCaseConfigBuilder;
import io.contract_testing.contractcase.configuration.PublishType;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

public class FunctionCallerRunVerificationTest {

  private static final ContractVerifier verifier = new ContractVerifier(
      ContractCaseConfigBuilder.aContractCaseConfig()
          .consumerName("Java Function Caller Example")
          .providerName("Java Function Implementer Example")
          .publish(PublishType.NEVER)
          .build());

  @AfterAll
  static void after() {
    verifier.close();
  }

  @Test
  @DisplayName("[VER-01] registerFunction on the verifier")
  public void testVerify() {
    var functions = new FunctionCallerFunctions();
    functions.registerAll(verifier);

    verifier.runVerification(
        functions.withStateHandlers(ContractCaseConfigBuilder.aContractCaseConfig())
            .printResults(true)
            .throwOnFail(true)
            .build());
  }
}
