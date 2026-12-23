package io.contract_testing.contractcase.dsl.states;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.contract_testing.contractcase.dsl.DslMatcher;
import io.contract_testing.contractcase.dsl.matchers.modifiers.ShapedLike;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Prepares the variables of a state for the contract. Used by the generated
 * {@link InStateWithVariables}; this class is hand-written.
 */
final class StateVariables {

  private static final ObjectMapper mapper = new ObjectMapper();

  private StateVariables() {
  }

  /**
   * Makes each variable match by type, unless it's already a matcher. This is what lets a state
   * handler return a different value from the one in the contract.
   *
   * @param variables a map (or any object that serialises to one) of variable names to values
   * @return the same variables, in the same order, with the plain values wrapped
   */
  static Map<String, Object> matchedByType(Object variables) {
    final Map<?, ?> values = variables instanceof Map<?, ?> map
        ? map
        : mapper.convertValue(variables, new TypeReference<Map<String, Object>>() {
        });

    final var matched = new LinkedHashMap<String, Object>();
    values.forEach((name, value) ->
        matched.put(String.valueOf(name), isMatcher(value) ? value : new ShapedLike(value)));
    return matched;
  }

  private static boolean isMatcher(Object value) {
    return value instanceof DslMatcher
        || (value instanceof Map<?, ?> map && map.containsKey("_case:matcher:type"));
  }
}
