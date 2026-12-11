package io.contract_testing.contractcase.test.function;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.NullNode;
import io.contract_testing.contractcase.ContractDefiner;
import io.contract_testing.contractcase.InteractionDefinition;
import io.contract_testing.contractcase.configuration.ContractCaseConfig.ContractCaseConfigBuilder;
import io.contract_testing.contractcase.configuration.IndividualFailedTestConfig.IndividualFailedTestConfigBuilder;
import io.contract_testing.contractcase.configuration.IndividualSuccessTestConfig.IndividualSuccessTestConfigBuilder;
import io.contract_testing.contractcase.configuration.InteractionSetup;
import io.contract_testing.contractcase.configuration.PublishType;
import io.contract_testing.contractcase.dsl.interactions.functions.WillCallFunction;
import io.contract_testing.contractcase.dsl.interactions.functions.WillCallFunctionWithNamedArguments;
import io.contract_testing.contractcase.dsl.interactions.functions.WillCallThrowingFunction;
import io.contract_testing.contractcase.dsl.interactions.functions.WillCallThrowingFunctionWithNamedArguments;
import io.contract_testing.contractcase.dsl.matchers.modifiers.ShapedLike;
import io.contract_testing.contractcase.dsl.matchers.primitives.AnyInteger;
import io.contract_testing.contractcase.dsl.matchers.strings.StringContaining;
import io.contract_testing.contractcase.dsl.states.InState;
import io.contract_testing.contractcase.exceptions.FunctionCompletedExceptionally;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

public class FunctionCallerExampleTest {

  private static final ObjectMapper mapper = new ObjectMapper();

  private static ContractDefiner contract;

  @BeforeAll
  static void before() {
    contract = new ContractDefiner(
        ContractCaseConfigBuilder.aContractCaseConfig()
            .consumerName("Java Function Caller Example")
            .providerName("Java Function Implementer Example")
            .publish(PublishType.NEVER)
       //     .changedContracts(ChangedContractsBehaviour.OVERWRITE)
       //     .logLevel(LogLevel.MAINTAINER_DEBUG)
            .adviceOverrides(Map.of(
                "OVERWRITE_CONTRACTS_NEEDED",
                "Please re-run this test, but:\nFirst uncomment the changedContracts line in this unit test"))
            .build());
  }

  @AfterAll
  static void after() {
    contract.endRecord();
  }

  /**
   * Calls the mock function that ContractCase provides for this interaction. Arguments and the
   * return value cross the boundary as JSON strings.
   */
  private static String callMock(InteractionSetup setupInfo, String... jsonArgs) {
    return setupInfo.getFunction(setupInfo.getMockSetup("functionHandle"))
        .apply(List.of(jsonArgs));
  }

  private static String parse(String json) {
    try {
      return mapper.readValue(json, String.class);
    } catch (JsonProcessingException e) {
      throw new RuntimeException(e);
    }
  }

  public record SecondLayer(int b) {

  }

  public record FirstLayer(SecondLayer a, String c) {

  }

  private static FirstLayer parseComplex(String json) {
    try {
      return mapper.readValue(json, FirstLayer.class);
    } catch (JsonProcessingException e) {
      throw new RuntimeException(e);
    }
  }

  @Test
  @DisplayName("[FC-01] function with no arguments")
  public void testZeroArgs() {
    contract.runInteraction(
        new InteractionDefinition<>(
            List.of(),
            WillCallFunction.builder()
                .functionName("zeroArgs")
                .arguments(List.of())
                // The builder rejects a Java null, so pass Jackson's JSON null instead
                .returnValue(NullNode.getInstance())
                .build()),
        IndividualSuccessTestConfigBuilder.<String>builder()
            .withTrigger((setupInfo) -> parse(callMock(setupInfo)))
            .withTestResponse((result, setupInfo) -> {
              assertThat(result).isNull();
            }));
  }

  @Test
  @DisplayName("[FC-02] function with literal arguments")
  public void testConcatenate() {
    contract.runInteraction(
        new InteractionDefinition<>(
            List.of(),
            WillCallFunction.builder()
                .functionName("concatenate")
                .arguments(List.of("example", 2))
                .returnValue("example2")
                .build()),
        IndividualSuccessTestConfigBuilder.<String>builder()
            .withTrigger((setupInfo) -> parse(callMock(setupInfo, "\"example\"", "2")))
            .withTestResponse((result, setupInfo) -> {
              assertThat(result).isEqualTo("example2");
            }));
  }

  @Test
  @DisplayName("[FC-03] matcher in an argument")
  public void testPageNumbers() {
    contract.runInteraction(
        new InteractionDefinition<>(
            List.of(),
            WillCallFunction.builder()
                .functionName("pageNumbers")
                .arguments(List.of(new AnyInteger(2)))
                .returnValue("2 pages")
                .build()),
        IndividualSuccessTestConfigBuilder.<String>builder()
            .withTrigger((setupInfo) -> parse(callMock(setupInfo, "2")))
            .withTestResponse((result, setupInfo) -> {
              assertThat(result).isEqualTo("2 pages");
            }));
  }

  @Test
  @DisplayName("[FC-05] complex return value, stripMatchers")
  public void testComplexReturn() {
    var returnValueDefinition = Map.of(
        "a", Map.of("b", new AnyInteger(2)),
        "c", "d");

    contract.runInteraction(
        new InteractionDefinition<>(
            List.of(),
            WillCallFunction.builder()
                .functionName("complexReturn")
                .arguments(List.of(new AnyInteger(2)))
                .returnValue(returnValueDefinition)
                .build()),
        IndividualSuccessTestConfigBuilder.<FirstLayer>builder()
            .withTrigger((setupInfo) -> parseComplex(callMock(setupInfo, "2")))
            .withTestResponse((result, setupInfo) -> {
              assertThat(result).isEqualTo(new FirstLayer(new SecondLayer(2), "d"));
              assertThat(parseComplex(contract.stripMatchers(returnValueDefinition)))
                  .isEqualTo(result);
              assertThat(contract.stripMatchers(returnValueDefinition, FirstLayer.class))
                  .isEqualTo(result);
            }));
  }

  @Test
  @DisplayName("[FC-06] states on a function interaction")
  public void testKeyValueStore() {
    contract.runInteraction(
        new InteractionDefinition<>(
            List.of(
                new InState("The map is not null"),
                new InState("The key 'foo' is set to 'bar'")),
            WillCallFunction.builder()
                .functionName("keyValueStore")
                .arguments(List.of("foo"))
                .returnValue("bar")
                .build()),
        IndividualSuccessTestConfigBuilder.<String>builder()
            .withTrigger((setupInfo) -> parse(callMock(setupInfo, "\"foo\"")))
            .withTestResponse((result, setupInfo) -> {
              assertThat(result).isEqualTo("bar");
            }));
  }

  @Test
  @DisplayName("[FC-07] function that throws")
  public void testThrowsError() {
    contract.runThrowingInteraction(
        new InteractionDefinition<>(
            List.of(),
            WillCallThrowingFunction.builder()
                .functionName("throwsError")
                .arguments(List.of())
                .errorClassName("CustomException")
                .build()),
        IndividualFailedTestConfigBuilder.<String>builder()
            .withTrigger((setupInfo) -> parse(callMock(setupInfo)))
            .withTestErrorResponse((exception, setupInfo) -> {
              assertThat(exception).isInstanceOf(FunctionCompletedExceptionally.class);
              assertThat(((FunctionCompletedExceptionally) exception).getErrorClassName())
                  .isEqualTo("CustomException");
            }));
  }

  @Test
  @DisplayName("[FC-08] function that throws error internals")
  public void testThrowsErrorWithInternals() {
    contract.runThrowingInteraction(
        new InteractionDefinition<>(
            List.of(),
            WillCallThrowingFunction.builder()
                .functionName("throwsErrorWithInternals")
                .arguments(List.of("example"))
                .errorClassName("ErrorWithInternalsException")
                .errorInternals(new ShapedLike(Map.of("code", 123, "detail", "some detail")))
                .responseName("throwing an ErrorWithInternals with error internals")
                .build()),
        IndividualFailedTestConfigBuilder.<String>builder()
            .withTrigger((setupInfo) -> parse(callMock(setupInfo, "\"example\"")))
            .withTestErrorResponse((exception, setupInfo) -> {
              assertThat(exception).isInstanceOf(FunctionCompletedExceptionally.class);
              var thrown = (FunctionCompletedExceptionally) exception;
              assertThat(thrown.getErrorClassName()).isEqualTo("ErrorWithInternalsException");
              // During definition, the mock throws the example error internals from the matcher
              assertThat(thrown.getErrorInternals())
                  .isEqualTo(Map.of("code", 123, "detail", "some detail"));
            }));
  }

  @Test
  @DisplayName("[FC-09] named arguments")
  public void testNamedArgs() {
    contract.runInteraction(
        new InteractionDefinition<>(
            List.of(),
            WillCallFunctionWithNamedArguments.builder()
                .functionName("namedArgs")
                .invocationName("named args with name and count")
                .arguments(List.of(Map.of("name", "example", "count", new AnyInteger(2))))
                .returnValue("example2")
                .build()),
        IndividualSuccessTestConfigBuilder.<String>builder()
            .withTrigger((setupInfo) -> parse(
                callMock(setupInfo, "{\"name\": \"example\", \"count\": 2}")))
            .withTestResponse((result, setupInfo) -> {
              assertThat(result).isEqualTo("example2");
            }));
  }

  @Test
  @DisplayName("[FC-10] named arguments, throwing")
  public void testNamedArgsThrows() {
    contract.runThrowingInteraction(
        new InteractionDefinition<>(
            List.of(),
            WillCallThrowingFunctionWithNamedArguments.builder()
                .functionName("namedArgsThrows")
                .invocationName("named args with name")
                .arguments(List.of(Map.of("name", "example")))
                .errorClassName("CustomException")
                .message(new StringContaining("went wrong", "something went wrong"))
                .build()),
        IndividualFailedTestConfigBuilder.<String>builder()
            .withTrigger((setupInfo) -> parse(callMock(setupInfo, "{\"name\": \"example\"}")))
            .withTestErrorResponse((exception, setupInfo) -> {
              assertThat(exception).isInstanceOf(FunctionCompletedExceptionally.class);
              assertThat(((FunctionCompletedExceptionally) exception).getErrorClassName())
                  .isEqualTo("CustomException");
            }));
  }
}
