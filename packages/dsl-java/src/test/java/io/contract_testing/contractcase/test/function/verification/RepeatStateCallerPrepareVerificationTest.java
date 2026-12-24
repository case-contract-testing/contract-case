package io.contract_testing.contractcase.test.function.verification;

import io.contract_testing.contractcase.ContractVerifier;
import io.contract_testing.contractcase.configuration.ContractCaseConfig.ContractCaseConfigBuilder;
import io.contract_testing.contractcase.configuration.PublishType;
import io.contract_testing.contractcase.configuration.StateHandler;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

public class RepeatStateCallerPrepareVerificationTest {

  private static final ContractVerifier contract = new ContractVerifier(ContractCaseConfigBuilder.aContractCaseConfig()
      .consumerName("repeated state caller")
      .providerName("repeated state implementer")
      .publish(PublishType.NEVER)
      .build());

  Integer value = 0;

  @Test
  @DisplayName("[CORE-STATE-14] many states don't interfere (verifier), prepared")
  public void testVerify() {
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
    contract.close();
  }

  @AfterAll
  static void after() {
    contract.close();
  }
}
