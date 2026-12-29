package io.contract_testing.contractcase.test.function;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.contract_testing.contractcase.ContractDefiner;
import io.contract_testing.contractcase.InteractionDefinition;
import io.contract_testing.contractcase.configuration.ChangedContractsBehaviour;
import io.contract_testing.contractcase.configuration.ContractCaseConfig.ContractCaseConfigBuilder;
import io.contract_testing.contractcase.configuration.PublishType;
import io.contract_testing.contractcase.dsl.interactions.functions.WillReceiveFunctionCall;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Specific to the Java wrapper: {@code registerFunction} has an overload for each arity up to 7.
 * FN-ID-08 covers 0 to 3 arguments, because that's what every language's contract contains.
 */
public class FunctionArityTest {

  private static final ObjectMapper mapper = new ObjectMapper();

  private static final List<String> ARGUMENTS = List.of("a", "b", "c", "d", "e", "f", "g");

  @TempDir
  Path contractDir;

  private ContractDefiner contract;

  @BeforeEach
  void before() {
    contract = new ContractDefiner(
        ContractCaseConfigBuilder.aContractCaseConfig()
            .consumerName("function arity execution")
            .providerName("function arity definer")
            .contractDir(contractDir.toString())
            .changedContracts(ChangedContractsBehaviour.OVERWRITE)
            .publish(PublishType.NEVER)
            .build());
  }

  @AfterEach
  void after() {
    contract.endRecord();
  }

  @Test
  @DisplayName("registered function with 4 arguments")
  void fourArguments() {
    contract.registerFunction("ECHO",
        (String a, String b, String c, String d) -> echo(a, b, c, d));
    runInteractionWithArguments(4);
  }

  @Test
  @DisplayName("registered function with 5 arguments")
  void fiveArguments() {
    contract.registerFunction("ECHO",
        (String a, String b, String c, String d, String e) -> echo(a, b, c, d, e));
    runInteractionWithArguments(5);
  }

  @Test
  @DisplayName("registered function with 6 arguments")
  void sixArguments() {
    contract.registerFunction("ECHO",
        (String a, String b, String c, String d, String e, String f) -> echo(a, b, c, d, e, f));
    runInteractionWithArguments(6);
  }

  @Test
  @DisplayName("registered function with 7 arguments")
  void sevenArguments() {
    contract.registerFunction("ECHO",
        (String a, String b, String c, String d, String e, String f, String g) ->
            echo(a, b, c, d, e, f, g));
    runInteractionWithArguments(7);
  }

  private void runInteractionWithArguments(int arity) {
    var arguments = ARGUMENTS.subList(0, arity);
    contract.runInteraction(new InteractionDefinition<>(
        List.of(),
        WillReceiveFunctionCall.builder()
            .functionName("ECHO")
            .arguments(new ArrayList<>(arguments))
            .returnValue(String.join(",", arguments))
            .build()));
  }

  /**
   * Joins its (JSON string encoded) arguments with commas, and returns the result as JSON.
   */
  private static String echo(String... jsonArgs) {
    return toJson(Arrays.stream(jsonArgs)
        .map(FunctionArityTest::fromJson)
        .collect(Collectors.joining(",")));
  }

  private static String fromJson(String json) {
    try {
      return mapper.readValue(json, String.class);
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
