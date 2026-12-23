package io.contract_testing.contractcase.test.dsl;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.contract_testing.contractcase.dsl.interactions.functions.WillCallFunction;
import io.contract_testing.contractcase.dsl.interactions.functions.WillReceiveFunctionCall;
import io.contract_testing.contractcase.dsl.matchers.convenience.StringStateVariable;
import io.contract_testing.contractcase.dsl.matchers.strings.AnyString;
import io.contract_testing.contractcase.dsl.states.InStateWithVariables;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Specific to the Java wrapper: the JSON that DSL objects are written as, where the contracts don't
 * already cover it.
 */
public class DslJsonTest {

  private static final ObjectMapper mapper = new ObjectMapper();

  private static JsonNode json(Object value) {
    return mapper.valueToTree(value);
  }

  @Test
  @DisplayName("state variables are matched by type")
  void stateVariablesAreMatchedByType() {
    var variable = json(new InStateWithVariables("A user exists", Map.of("userId", "123")))
        .at("/variables/userId");

    assertThat(variable.path("_case:matcher:type").asText()).isEqualTo("_case:CascadingContext");
    assertThat(variable.path("_case:context:matchBy").asText()).isEqualTo("type");
    assertThat(variable.path("_case:matcher:child").asText()).isEqualTo("123");
  }

  @Test
  @DisplayName("state variables that are already matchers aren't changed")
  void matcherStateVariablesAreNotWrapped() {
    var matcher = new AnyString("123");

    assertThat(json(new InStateWithVariables("A user exists", Map.of("userId", matcher)))
        .at("/variables/userId")).isEqualTo(json(matcher));
  }

  @Test
  @DisplayName("StringStateVariable is a state variable that resolves to a string")
  void stringStateVariable() {
    assertThat(json(new StringStateVariable("userId"))).isEqualTo(json(Map.of(
        "_case:matcher:type", "_case:ContextVariable",
        "_case:matcher:variableName", "userId",
        "_case:matcher:resolvesTo", "string"
    )));
  }

  @Test
  @DisplayName("function interactions accept null return values from the builder and constructor")
  void nullReturnValues() {
    assertThat(json(WillCallFunction.builder()
        .functionName("zeroArgs")
        .arguments(List.of())
        .returnValue(null)
        .build()).at("/response/success").isNull()).isTrue();
    assertThat(json(new WillReceiveFunctionCall("zeroArgs", List.of(), null))
        .at("/response/success").isNull()).isTrue();
  }
}
