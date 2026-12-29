package io.contract_testing.contractcase.test.function;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import io.contract_testing.contractcase.dsl.matchers.arrays.ArrayContains;
import io.contract_testing.contractcase.dsl.matchers.arrays.ArrayEachEntryMatchesWithExample;
import io.contract_testing.contractcase.dsl.matchers.arrays.ArrayLength;
import io.contract_testing.contractcase.dsl.matchers.arrays.ArrayStartsWith;
import io.contract_testing.contractcase.dsl.matchers.convenience.And;
import io.contract_testing.contractcase.dsl.matchers.convenience.NamedMatch;
import io.contract_testing.contractcase.dsl.matchers.convenience.WithExample;
import io.contract_testing.contractcase.dsl.matchers.modifiers.ExactlyLike;
import io.contract_testing.contractcase.dsl.matchers.modifiers.ShapedLike;
import io.contract_testing.contractcase.dsl.matchers.objects.ObjectEachKeyMatches;
import io.contract_testing.contractcase.dsl.matchers.objects.ObjectEachValueMatches;
import io.contract_testing.contractcase.dsl.matchers.primitives.AnyBoolean;
import io.contract_testing.contractcase.dsl.matchers.primitives.AnyInteger;
import io.contract_testing.contractcase.dsl.matchers.primitives.AnyNull;
import io.contract_testing.contractcase.dsl.matchers.primitives.AnyNumber;
import io.contract_testing.contractcase.dsl.matchers.strings.AnyString;
import io.contract_testing.contractcase.dsl.matchers.strings.StringContaining;
import io.contract_testing.contractcase.dsl.matchers.strings.StringPrefix;
import io.contract_testing.contractcase.dsl.states.InState;
import io.contract_testing.contractcase.exceptions.FunctionCompletedExceptionally;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

// The order of the interactions is part of the contract, so it must be the same in every language
@DisplayName("FN-CD: defining a function caller")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class FnCdDefineTest {

  private static final ObjectMapper mapper = new ObjectMapper();

  private static ContractDefiner contract;

  @BeforeAll
  static void before() {
    contract = new ContractDefiner(
        ContractCaseConfigBuilder.aContractCaseConfig()
            .consumerName("function caller")
            .providerName("function execution")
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

  private static <T> T parseAs(String json, Class<T> type) {
    try {
      return mapper.readValue(json, type);
    } catch (JsonProcessingException e) {
      throw new RuntimeException(e);
    }
  }

  private static String parse(String json) {
    return parseAs(json, String.class);
  }

  public record SecondLayer(int b) {

  }

  public record FirstLayer(SecondLayer a, String c) {

  }

  @Test
  @Order(1)
  @DisplayName("[FN-CD-01] function with no arguments")
  public void testZeroArgs() {
    contract.runInteraction(
        new InteractionDefinition<>(
            List.of(),
            WillCallFunction.builder()
                .functionName("zeroArgs")
                .arguments(List.of())
                .returnValue(null)
                .build()),
        IndividualSuccessTestConfigBuilder.<String>builder()
            .withTrigger((setupInfo) -> parse(callMock(setupInfo)))
            .withTestResponse((result, setupInfo) -> {
              assertThat(result).isNull();
            }));
  }

  @Test
  @Order(2)
  @DisplayName("[FN-CD-02] function with literal arguments")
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
  @Order(3)
  @DisplayName("[FN-CD-03] matcher in an argument")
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
  @Order(4)
  @DisplayName("[FN-CD-04] matcher nested inside an argument")
  public void testContainsBanana() {
    contract.runInteraction(
        new InteractionDefinition<>(
            List.of(),
            WillCallFunction.builder()
                .functionName("containsBanana")
                .arguments(List.of(Map.of(
                    "one", new ArrayContains(List.of(Map.of("banana", "yellow"))))))
                .returnValue(new NamedMatch("void", new AnyNull()))
                .responseName("returns void")
                .build()),
        IndividualSuccessTestConfigBuilder.<String>builder()
            .withTrigger((setupInfo) -> parse(
                callMock(setupInfo, "{\"one\": [\"one\", \"two\", {\"banana\": \"yellow\"}]}")))
            .withTestResponse((result, setupInfo) -> {
              assertThat(result).isNull();
            }));
  }

  @Test
  @Order(5)
  @DisplayName("[FN-CD-05] complex return value, stripMatchers")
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
            .withTrigger((setupInfo) -> parseAs(callMock(setupInfo, "2"), FirstLayer.class))
            .withTestResponse((result, setupInfo) -> {
              assertThat(result).isEqualTo(new FirstLayer(new SecondLayer(2), "d"));
              assertThat(parseAs(contract.stripMatchers(returnValueDefinition), FirstLayer.class))
                  .isEqualTo(result);
              assertThat(contract.stripMatchers(returnValueDefinition, FirstLayer.class))
                  .isEqualTo(result);
            }));
  }

  @Test
  @Order(6)
  @DisplayName("[FN-CD-06] states on a function interaction")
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
  @Order(7)
  @DisplayName("[FN-CD-07] function that throws")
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
  @Order(8)
  @DisplayName("[FN-CD-08] function that throws error internals")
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
  @Order(9)
  @DisplayName("[FN-CD-09] named invocation")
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
  @Order(10)
  @DisplayName("[FN-CD-10] named invocation, throwing")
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

  @Test
  @Order(11)
  @DisplayName("[FN-CD-11] primitive matchers")
  public void testDescribeValues() {
    contract.runInteraction(
        new InteractionDefinition<>(
            List.of(),
            WillCallFunction.builder()
                .functionName("describeValues")
                .arguments(List.of(new AnyBoolean(true), new AnyNumber(1.5), new AnyNull()))
                .returnValue(new And(List.of(
                    new AnyString("true 1.5 null"),
                    new StringContaining("1.5", "true 1.5 null"))))
                .build()),
        IndividualSuccessTestConfigBuilder.<String>builder()
            .withTrigger((setupInfo) -> parse(callMock(setupInfo, "true", "1.5", "null")))
            .withTestResponse((result, setupInfo) -> {
              assertThat(result).isEqualTo("true 1.5 null");
            }));
  }

  @Test
  @Order(12)
  @DisplayName("[FN-CD-12] array matchers")
  public void testTotal() {
    contract.runInteraction(
        new InteractionDefinition<>(
            List.of(),
            WillCallFunction.builder()
                .functionName("total")
                .arguments(List.of(
                    new ArrayEachEntryMatchesWithExample(new AnyNumber(1), List.of(1, 2, 3)),
                    new WithExample(new ArrayLength(1, 3), List.of("a", "b"))))
                .returnValue(new ArrayStartsWith(List.of(6, new AnyString("items"))))
                .build()),
        IndividualSuccessTestConfigBuilder.<List<?>>builder()
            .withTrigger((setupInfo) ->
                parseAs(callMock(setupInfo, "[1, 2, 3]", "[\"a\", \"b\"]"), List.class))
            .withTestResponse((result, setupInfo) -> {
              assertThat(result).isEqualTo(List.of(6, "items"));
            }));
  }

  @Test
  @Order(13)
  @DisplayName("[FN-CD-13] object matchers")
  public void testCountKeys() {
    contract.runInteraction(
        new InteractionDefinition<>(
            List.of(),
            WillCallFunction.builder()
                .functionName("countKeys")
                .arguments(List.of(new WithExample(
                    new And(List.of(
                        new ObjectEachKeyMatches(new StringPrefix("id-", new AnyString("1"))),
                        new ObjectEachValueMatches(new AnyInteger(1)))),
                    Map.of("id-1", 1, "id-2", 2))))
                .returnValue(new ExactlyLike(Map.of("count", 2)))
                .build()),
        IndividualSuccessTestConfigBuilder.<Map<?, ?>>builder()
            .withTrigger((setupInfo) ->
                parseAs(callMock(setupInfo, "{\"id-1\": 1, \"id-2\": 2}"), Map.class))
            .withTestResponse((result, setupInfo) -> {
              assertThat(result).isEqualTo(Map.of("count", 2));
            }));
  }
}
