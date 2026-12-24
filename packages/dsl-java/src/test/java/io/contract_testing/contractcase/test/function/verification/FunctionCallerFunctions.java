package io.contract_testing.contractcase.test.function.verification;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.contract_testing.contractcase.ContractVerifier;
import io.contract_testing.contractcase.configuration.ContractCaseConfig.ContractCaseConfigBuilder;
import io.contract_testing.contractcase.configuration.StateHandler;
import io.contract_testing.contractcase.test.function.ErrorWithInternalsException;
import io.contract_testing.contractcase.test.function.FunctionCallerExampleTest.FirstLayer;
import io.contract_testing.contractcase.test.function.FunctionCallerExampleTest.SecondLayer;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The real implementations of the functions in the function caller contract (written by
 * {@code FunctionCallerExampleTest}), and the state handlers for its states. Shared by the
 * FN-IV-01, CORE-CFG-04 and CORE-CFG-09 tests, which all verify that contract.
 */
class FunctionCallerFunctions {

  private static final ObjectMapper mapper = new ObjectMapper();

  private Map<String, String> store = new HashMap<>();

  /**
   * Registers every FN-CD function on the verifier.
   */
  void registerAll(ContractVerifier verifier) {
    // FN-CD-01
    verifier.registerFunction("zeroArgs", () -> null);

    // FN-CD-02
    verifier.registerFunction("concatenate", (String s, String n) ->
        toJson(fromJson(s, String.class) + fromJson(n, Integer.class)));

    // FN-CD-03
    verifier.registerFunction("pageNumbers", (String n) ->
        toJson(fromJson(n, Integer.class) + " pages"));

    // FN-CD-04
    verifier.registerFunction("containsBanana", (String arg) -> null);

    // FN-CD-05: b is 10, not the example 2, which proves the matcher is used
    verifier.registerFunction("complexReturn", (String n) ->
        toJson(new FirstLayer(new SecondLayer(10), "d")));

    // FN-CD-06
    verifier.registerFunction("keyValueStore", (String key) ->
        toJson(store.get(fromJson(key, String.class))));

    // FN-CD-07
    verifier.registerFunction("throwsError", () -> {
      throw new CustomException("The message is ignored");
    });

    // FN-CD-08: the internals differ from the example, which proves only the shape is checked
    verifier.registerFunction("throwsErrorWithInternals", (String s) -> {
      throw new ErrorWithInternalsException(
          "The message is ignored", 456, "but the errorInternals shape is checked");
    });

    // FN-CD-09
    verifier.registerFunction("namedArgs", (String args) -> {
      var namedArgs = fromJson(args, Map.class);
      return toJson("" + namedArgs.get("name") + namedArgs.get("count"));
    });

    // FN-CD-10
    verifier.registerFunction("namedArgsThrows", (String args) -> {
      throw new CustomException("something went wrong");
    });

    // FN-CD-11
    verifier.registerFunction("describeValues", (String bool, String number, String nothing) ->
        toJson(fromJson(bool, Boolean.class)
            + " " + fromJson(number, Double.class)
            + " " + fromJson(nothing, Object.class)));

    // FN-CD-12
    verifier.registerFunction("total", (String numbers, String names) -> {
      var total = 0;
      for (var number : fromJson(numbers, Integer[].class)) {
        total += number;
      }
      return toJson(List.of(total, "items"));
    });

    // FN-CD-13
    verifier.registerFunction("countKeys", (String object) ->
        toJson(Map.of("count", fromJson(object, Map.class).size())));
  }

  /**
   * Adds the state handlers for FN-CD-06 to the given config.
   */
  ContractCaseConfigBuilder withStateHandlers(ContractCaseConfigBuilder config) {
    return config
        .stateHandler("The map is not null",
            StateHandler.setupFunction(() -> {
              store = new HashMap<>();
            }))
        .stateHandler("The key 'foo' is set to 'bar'",
            StateHandler.setupFunction(() -> {
              store.put("foo", "bar");
            }));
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
