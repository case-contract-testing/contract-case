package io.contract_testing.contractcase.test.function.verification;


import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.contract_testing.contractcase.ContractVerifier;
import io.contract_testing.contractcase.configuration.ContractCaseConfig.ContractCaseConfigBuilder;
import io.contract_testing.contractcase.configuration.InteractionSetup;
import io.contract_testing.contractcase.configuration.PublishType;
import io.contract_testing.contractcase.configuration.TestErrorResponseFunction;
import io.contract_testing.contractcase.configuration.TestResponseFunction;
import io.contract_testing.contractcase.configuration.TriggerGroup;
import io.contract_testing.contractcase.configuration.TriggerGroups;
import io.contract_testing.contractcase.exceptions.FunctionCompletedExceptionally;
import io.contract_testing.contractcase.test.function.FunctionImplementerExampleTest;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

public class FunctionImplementerVerificationTest {

  static final ObjectMapper mapper = new ObjectMapper();

  private static final ContractVerifier contract = new ContractVerifier(
      ContractCaseConfigBuilder.aContractCaseConfig()
          .consumerName("Java Function Implementer Example")
          .providerName("Java Function Caller Example")
          .publish(PublishType.NEVER)
          .build());

  private static String parse(String json) {
    try {
      return mapper.readValue(json, String.class);
    } catch (JsonProcessingException e) {
      throw new RuntimeException(e);
    }
  }

  /**
   * A trigger group that calls the function with the given (JSON encoded) arguments, and expects
   * the given return value. The response is registered under both the current {@code returns X}
   * description and the older {@code returning X} one.
   */
  private static TriggerGroup<String> returningGroup(
      String name, List<String> jsonArgs, String responseDescription, String expected) {
    TestResponseFunction<String> check = (String result, InteractionSetup setupInfo) ->
        assertThat(result).isEqualTo(expected);
    return new TriggerGroup<>(
        name,
        (InteractionSetup setupInfo) -> parse(
            setupInfo.getFunction(setupInfo.getMockSetup("functionHandle")).apply(jsonArgs)),
        Map.of(
            "returns " + responseDescription, check,
            "returning " + responseDescription, check),
        Map.of());
  }

  /**
   * A trigger group that calls the function with the given (JSON encoded) arguments, and expects
   * it to throw.
   */
  private static TriggerGroup<String> throwingGroup(
      String name, List<String> jsonArgs, String responseName, TestErrorResponseFunction check) {
    return new TriggerGroup<>(
        name,
        (InteractionSetup setupInfo) -> parse(
            setupInfo.getFunction(setupInfo.getMockSetup("functionHandle")).apply(jsonArgs)),
        Map.of(),
        Map.of(responseName, check));
  }

  private static TestErrorResponseFunction expectErrorClass(String errorClassName) {
    return (Exception exception, InteractionSetup setupInfo) -> {
      assertThat(exception).isInstanceOf(FunctionCompletedExceptionally.class);
      assertThat(((FunctionCompletedExceptionally) exception).getErrorClassName())
          .isEqualTo(errorClassName);
    };
  }

  @Test
  @DisplayName("[VER-04] trigger groups for function contracts")
  public void testVerify() {
    var triggers = new TriggerGroups()
        // FI-01
        .addTriggerGroup(returningGroup(
            "An invocation of NO ARG FUNCTION()", List.of(), "null", null))
        // FI-02
        .addTriggerGroup(returningGroup(
            "An invocation of HAS ARGS FUNCTION( \"example\", 2 )",
            List.of("\"example\"", "2"),
            "\"example2\"", "example2"))
        // FI-03
        .addTriggerGroup(returningGroup(
            "page message", List.of("2"), "\"2 pages\"", "2 pages"))
        // FI-04
        .addTriggerGroup(throwingGroup(
            "An invocation of THROWING FUNCTION()",
            List.of(),
            "throwing a CustomException",
            expectErrorClass("CustomException")))
        // FI-05
        .addTriggerGroup(throwingGroup(
            "An invocation of THROWING FUNCTION WITH ERROR INTERNALS()",
            List.of(),
            "throwing an ErrorWithInternals with error internals",
            (Exception exception, InteractionSetup setupInfo) -> {
              expectErrorClass("ErrorWithInternalsException").call(exception, setupInfo);
              var thrown = (FunctionCompletedExceptionally) exception;
              assertThat(thrown.getErrorInternals()).isInstanceOf(Map.class);
              var errorInternals = (Map<?, ?>) thrown.getErrorInternals();
              assertThat(errorInternals.get("code")).isInstanceOf(Integer.class);
              assertThat(errorInternals.get("detail")).isInstanceOf(String.class);
            }))
        // FI-06
        .addTriggerGroup(returningGroup(
            "named args with name and count",
            List.of("{\"name\": \"example\", \"count\": 2}"),
            "\"example2\"", "example2"))
        // FI-07
        .addTriggerGroup(throwingGroup(
            "named args with name",
            List.of("{\"name\": \"example\"}"),
            "throwing a CustomException with message: a string containing \"went wrong\"",
            expectErrorClass("CustomException")));

    // FI-08
    for (int arity = 0; arity <= 7; arity++) {
      var args = FunctionImplementerExampleTest.ARITY_ARGUMENTS.subList(0, arity);
      var jsonArgs = args.stream().map(arg -> "\"" + arg + "\"").toList();
      var expected = String.join(",", args);
      var argsDescription = jsonArgs.isEmpty() ? "()" : "( " + String.join(", ", jsonArgs) + " )";
      triggers.addTriggerGroup(returningGroup(
          "An invocation of " + FunctionImplementerExampleTest.arityHandle(arity)
              + argsDescription,
          jsonArgs,
          "\"" + expected + "\"", expected));
    }

    contract.runVerification(ContractCaseConfigBuilder.aContractCaseConfig()
        //  .logLevel(LogLevel.MAINTAINER_DEBUG)
        .printResults(true)
        .throwOnFail(true)
        .triggers(triggers)
        .build()
    );
  }

  @AfterAll
  static void after() {
    contract.close();
  }
}
