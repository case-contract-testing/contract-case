package io.contract_testing.contractcase.test.function;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.NullNode;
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
import org.junit.jupiter.api.Test;

public class FunctionImplementerExampleTest {

  static final ObjectMapper mapper = new ObjectMapper();
  private static final ContractDefiner contract = new ContractDefiner(
      ContractCaseConfig.ContractCaseConfigBuilder.aContractCaseConfig()
          .consumerName("Java Function Implementer Example")
          .providerName("Java Function Caller Example")
          .changedContracts(ChangedContractsBehaviour.OVERWRITE)
          .publish(PublishType.NEVER)
          .build());

  @AfterAll
  static void after() {
    contract.endRecord();
  }

  @Test
  @DisplayName("[FI-01] function with no arguments")
  public void testNoArgFunction() {
    contract.registerFunction("NO ARG FUNCTION", () -> null);
    contract.runInteraction(new InteractionDefinition<>(
        List.of(),
        WillReceiveFunctionCall.builder()
            .functionName("NO ARG FUNCTION")
            .arguments(List.of())
            // The builder rejects a Java null, so pass Jackson's JSON null instead
            .returnValue(NullNode.getInstance())
            .build()));
  }

  @Test
  @DisplayName("[FI-02] function with literal arguments")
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
  @DisplayName("[FI-03] matcher argument, invocation name")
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
  @DisplayName("[FI-04] function that throws")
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
  @DisplayName("[FI-05] function that throws error internals")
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
  @DisplayName("[FI-06] named arguments")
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
  @DisplayName("[FI-07] named arguments, throwing")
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
  @DisplayName("[FI-08] registered function arities")
  public void testRegisteredFunctionArities() {
    contract.registerFunction(arityHandle(0), () -> echo());
    contract.registerFunction(arityHandle(1), (String a) -> echo(a));
    contract.registerFunction(arityHandle(2), (String a, String b) -> echo(a, b));
    contract.registerFunction(arityHandle(3), (String a, String b, String c) -> echo(a, b, c));
    contract.registerFunction(arityHandle(4),
        (String a, String b, String c, String d) -> echo(a, b, c, d));
    contract.registerFunction(arityHandle(5),
        (String a, String b, String c, String d, String e) -> echo(a, b, c, d, e));
    contract.registerFunction(arityHandle(6),
        (String a, String b, String c, String d, String e, String f) -> echo(a, b, c, d, e, f));
    contract.registerFunction(arityHandle(7),
        (String a, String b, String c, String d, String e, String f, String g) ->
            echo(a, b, c, d, e, f, g));

    for (int arity = 0; arity <= 7; arity++) {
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
   * The arguments given to the FI-08 functions, in order.
   */
  public static final List<String> ARITY_ARGUMENTS = List.of("a", "b", "c", "d", "e", "f", "g");

  /**
   * The handle of the FI-08 function that takes the given number of arguments.
   */
  public static String arityHandle(int arity) {
    return "FUNCTION WITH " + arity + " ARGS";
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
