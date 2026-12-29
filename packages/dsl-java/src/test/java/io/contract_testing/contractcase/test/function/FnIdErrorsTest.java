package io.contract_testing.contractcase.test.function;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.contract_testing.contractcase.ContractDefiner;
import io.contract_testing.contractcase.InteractionDefinition;
import io.contract_testing.contractcase.configuration.ContractCaseConfig.ContractCaseConfigBuilder;
import io.contract_testing.contractcase.configuration.ContractCaseConfig;
import io.contract_testing.contractcase.configuration.LogLevel;
import io.contract_testing.contractcase.configuration.PublishType;
import io.contract_testing.contractcase.dsl.interactions.functions.WillReceiveFunctionCall;
import io.contract_testing.contractcase.dsl.interactions.functions.WillReceiveFunctionCallAndThrow;
import io.contract_testing.contractcase.dsl.matchers.primitives.AnyNull;
import io.contract_testing.contractcase.exceptions.ContractCaseConfigurationError;
import io.contract_testing.contractcase.exceptions.ContractCaseExpectationsNotMet;
import io.contract_testing.contractcase.test.function.verification.CustomException;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

/**
 * Tests functions called by ContractCase that don't do what the contract says they will.
 * <p>
 * FN-ID-09 to FN-ID-11 share one definer and run in order, so that we can assert that endRecord()
 * fails after the failed interactions.
 */
@DisplayName("FN-ID: defining a function implementer, errors")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class FnIdErrorsTest {

  private static final ContractDefiner contract = new ContractDefiner(
      ContractCaseConfig.ContractCaseConfigBuilder.aContractCaseConfig()
          .consumerName("Broken Java Function Implementer Example")
          .providerName("Broken Java Function Caller Example")
          .publish(PublishType.NEVER)
          .logLevel(LogLevel.NONE)
          .printResults(false)
          .build());

  @BeforeAll
  static void registerFunctions() {
    contract.registerFunction("NoArgFunction", () -> null);
    contract.registerFunction("throwingFunction", () -> {
      throw new CustomException("Oh no");
    });
  }

  @Test
  @Order(1)
  @DisplayName("[FN-ID-09] a function that throws, when the contract says it returns")
  void throwsInsteadOfReturning() {
    // When you call a function that you say should return successfully
    // and it fails, we should get an ExpectationsNotMet
    assertThrows(
        ContractCaseExpectationsNotMet.class,
        () -> contract.runInteraction(new InteractionDefinition<>(
            List.of(),
            WillReceiveFunctionCall.builder()
                .arguments(List.of())
                .returnValue(new AnyNull())
                .functionName("throwingFunction")
                .build())));
  }

  @Test
  @Order(2)
  @DisplayName("[FN-ID-10] a function that returns, when the contract says it throws")
  void returnsInsteadOfThrowing() {
    // When you call a function that you say should throw, but it returns
    // successfully, we should get an ExpectationsNotMet
    assertThrows(
        ContractCaseExpectationsNotMet.class,
        () -> contract.runInteraction(new InteractionDefinition<>(
            List.of(),
            WillReceiveFunctionCallAndThrow.builder()
                .arguments(List.of())
                .errorClassName("CustomException")
                .functionName("NoArgFunction")
                .build())));
  }

  @Test
  @Order(3)
  @DisplayName("[FN-ID-11] endRecord() after failed interactions")
  void endRecordAfterFailures() {
    assertThrows(ContractCaseExpectationsNotMet.class, contract::endRecord);
  }

  @Test
  @Order(4)
  @DisplayName("[FN-ID-12] willReceiveFunctionCall for a handle that isn't registered")
  void missingRegisteredFunction() {
    // This has its own definer, because the shared one has already ended
    var ownContract = new ContractDefiner(
        ContractCaseConfigBuilder.aContractCaseConfig()
            .consumerName("Java Missing Configuration Consumer")
            .providerName("Java Missing Configuration Provider")
            .publish(PublishType.NEVER)
            .logLevel(LogLevel.NONE)
            .printResults(false)
            .build());

    var error = assertThrows(
        ContractCaseConfigurationError.class,
        () -> ownContract.runInteraction(
            new InteractionDefinition<>(
                List.of(),
                WillReceiveFunctionCall.builder()
                    .functionName("NOT REGISTERED")
                    .arguments(List.of())
                    .returnValue("anything")
                    .build())));
    assertThat(error.getErrorCode()).isEqualTo("MISSING_REGISTERED_FUNCTION");
  }
}
