package io.contract_testing.contractcase.test.function;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.contract_testing.contractcase.ContractDefiner;
import io.contract_testing.contractcase.InteractionDefinition;
import io.contract_testing.contractcase.configuration.ChangedContractsBehaviour;
import io.contract_testing.contractcase.configuration.ContractCaseConfig;
import io.contract_testing.contractcase.configuration.InvokableFunctions.InvokableFunction1;
import io.contract_testing.contractcase.configuration.PublishType;
import io.contract_testing.contractcase.dsl.interactions.functions.WillReceiveFunctionCall;
import io.contract_testing.contractcase.dsl.interactions.functions.WillReceiveFunctionCallAndThrow;
import io.contract_testing.contractcase.dsl.interactions.functions.WillReceiveNamedArgumentsToFunctionCall;
import io.contract_testing.contractcase.dsl.interactions.functions.WillReceiveNamedArgumentsToFunctionCallAndThrow;
import io.contract_testing.contractcase.dsl.matchers.modifiers.ShapedLike;
import io.contract_testing.contractcase.dsl.matchers.primitives.AnyInteger;
import io.contract_testing.contractcase.dsl.matchers.strings.StringContaining;
import io.contract_testing.contractcase.test.function.verification.CustomException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

// The order of the interactions is part of the contract, so it must be the same in every language
@DisplayName("FN-ID: defining a function implementer")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class FnIdDefineTest {

  static final ObjectMapper mapper = new ObjectMapper();
  private static final ContractDefiner contract = new ContractDefiner(
      ContractCaseConfig.ContractCaseConfigBuilder.aContractCaseConfig()
          .consumerName("function execution")
          .providerName("function definer")
          .changedContracts(ChangedContractsBehaviour.OVERWRITE)
          .publish(PublishType.NEVER)
          .build());

  @AfterAll
  static void after() {
    contract.endRecord();
  }

  @Test
  @Order(1)
  @DisplayName("[FN-ID-01] function with no arguments")
  public void testNoArgFunction() {
    contract.registerFunction("NO ARG FUNCTION", () -> null);
    contract.runInteraction(new InteractionDefinition<>(
        List.of(),
        WillReceiveFunctionCall.builder()
            .functionName("NO ARG FUNCTION")
            .arguments(List.of())
            .returnValue(null)
            .build()));
  }

  @Test
  @Order(2)
  @DisplayName("[FN-ID-02] function with literal arguments")
  public void testHasArgsFunction() {
    contract.registerFunction("HAS ARGS FUNCTION", (String s, String n) ->
        toJson(fromJson(s, String.class) + fromJson(n, Integer.class)));
    contract.runInteraction(new InteractionDefinition<>(
        List.of(),
        WillReceiveFunctionCall.builder()
            .functionName("HAS ARGS FUNCTION")
            .arguments(List.of("example", 2))
            .returnValue("example2")
            .build()));
  }

  @Test
  @Order(3)
  @DisplayName("[FN-ID-03] matcher argument, invocation name")
  public void testPageNumbers() {
    Function<Integer, String> functionUnderTest = (Integer num) -> num + " pages";

    contract.registerFunction("PAGE NUMBERS", convertJsonIntegerArg(functionUnderTest));
    // Java's WillReceiveFunctionCall has no invocationName parameter. The named-arguments
    // interaction is how Java sets one, and it writes the same request matcher as
    // willReceiveFunctionCall({ ..., invocationName }) does in the other wrappers.
    contract.runInteraction(new InteractionDefinition<>(
        List.of(),
        WillReceiveNamedArgumentsToFunctionCall.builder()
            .functionName("PAGE NUMBERS")
            .invocationName("page message")
            .arguments(List.of(new AnyInteger(2)))
            .returnValue("2 pages")
            .build()));
  }

  @Test
  @Order(4)
  @DisplayName("[FN-ID-04] function that throws")
  public void testThrowingFunction() {
    contract.registerFunction("THROWING FUNCTION", () -> {
      throw new CustomException("Oh no");
    });
    contract.runInteraction(new InteractionDefinition<>(
        List.of(),
        WillReceiveFunctionCallAndThrow.builder()
            .functionName("THROWING FUNCTION")
            .arguments(List.of())
            .errorClassName("CustomException")
            .build()));
  }

  @Test
  @Order(5)
  @DisplayName("[FN-ID-05] function that throws error internals")
  public void testThrowingFunctionWithErrorInternals() {
    contract.registerFunction("THROWING FUNCTION WITH ERROR INTERNALS", () -> {
      throw new ErrorWithInternalsException("Oh no", 123, "some detail");
    });
    contract.runInteraction(new InteractionDefinition<>(
        List.of(),
        WillReceiveFunctionCallAndThrow.builder()
            .functionName("THROWING FUNCTION WITH ERROR INTERNALS")
            .arguments(List.of())
            .errorClassName("ErrorWithInternalsException")
            .errorInternals(new ShapedLike(Map.of("code", 123, "detail", "some detail")))
            .responseName("throwing an ErrorWithInternals with error internals")
            .build()));
  }

  @Test
  @Order(6)
  @DisplayName("[FN-ID-06] named invocation")
  public void testNamedArgsFunction() {
    contract.registerFunction("NAMED ARGS FUNCTION", (String args) -> {
      var namedArgs = fromJson(args, Map.class);
      return toJson("" + namedArgs.get("name") + namedArgs.get("count"));
    });
    contract.runInteraction(new InteractionDefinition<>(
        List.of(),
        WillReceiveNamedArgumentsToFunctionCall.builder()
            .functionName("NAMED ARGS FUNCTION")
            .invocationName("named args with name and count")
            .arguments(List.of(Map.of("name", "example", "count", new AnyInteger(2))))
            .returnValue("example2")
            .build()));
  }

  @Test
  @Order(7)
  @DisplayName("[FN-ID-07] named invocation, throwing")
  public void testNamedArgsThrowingFunction() {
    contract.registerFunction("NAMED ARGS THROWING FUNCTION", (String args) -> {
      throw new CustomException("something went wrong");
    });
    contract.runInteraction(new InteractionDefinition<>(
        List.of(),
        WillReceiveNamedArgumentsToFunctionCallAndThrow.builder()
            .functionName("NAMED ARGS THROWING FUNCTION")
            .invocationName("named args with name")
            .arguments(List.of(Map.of("name", "example")))
            .errorClassName("CustomException")
            .message(new StringContaining("went wrong", "something went wrong"))
            .build()));
  }

  @Test
  // Java functions with 4 to 7 arguments are tested in FunctionArityTest
  @DisplayName("[FN-ID-08] registered function arities")
  public void testRegisteredFunctionArities() {
    contract.registerFunction(arityHandle(0), () -> echo());
    contract.registerFunction(arityHandle(1), (String a) -> echo(a));
    contract.registerFunction(arityHandle(2), (String a, String b) -> echo(a, b));
    contract.registerFunction(arityHandle(3), (String a, String b, String c) -> echo(a, b, c));

    for (int arity = 0; arity <= 3; arity++) {
      var arguments = new ArrayList<Object>(ARITY_ARGUMENTS.subList(0, arity));
      contract.runInteraction(new InteractionDefinition<>(
          List.of(),
          WillReceiveFunctionCall.builder()
              .functionName(arityHandle(arity))
              .arguments(arguments)
              .returnValue(String.join(",", ARITY_ARGUMENTS.subList(0, arity)))
              .build()));
    }
  }

  /**
   * The arguments given to the FN-ID-08 functions, in order.
   */
  public static final List<String> ARITY_ARGUMENTS = List.of("a", "b", "c");

  /**
   * The handle of the FN-ID-08 function that takes the given number of arguments.
   */
  public static String arityHandle(int arity) {
    return "ARITY " + arity + " FUNCTION";
  }

  /**
   * Joins its (JSON string encoded) arguments with commas, and returns the result as JSON.
   */
  private static String echo(String... jsonArgs) {
    return toJson(Arrays.stream(jsonArgs)
        .map(arg -> fromJson(arg, String.class))
        .collect(Collectors.joining(",")));
  }

  private static InvokableFunction1<RuntimeException> convertJsonIntegerArg(
      Function<Integer, String> functionUnderTest) {
    return (String a) -> toJson(functionUnderTest.apply(fromJson(a, Integer.class)));
  }

  private static <T> T fromJson(String json, Class<T> clazz) {
    try {
      return mapper.readValue(json, clazz);
    } catch (JsonProcessingException e) {
      throw new RuntimeException("Unable to parse argument", e);
    }
  }

  private static String toJson(Object value) {
    try {
      return mapper.writeValueAsString(value);
    } catch (JsonProcessingException e) {
      throw new RuntimeException("Unable to serialise return value", e);
    }
  }
}
