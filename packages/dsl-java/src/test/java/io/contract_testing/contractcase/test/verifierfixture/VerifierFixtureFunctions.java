package io.contract_testing.contractcase.test.verifierfixture;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.contract_testing.contractcase.ContractVerifier;
import io.contract_testing.contractcase.configuration.ContractCaseConfig.ContractCaseConfigBuilder;
import io.contract_testing.contractcase.configuration.StateHandler;

/**
 * The functions and state handlers for verifying the function caller fixture contract (FIX-01),
 * which {@link VerifierFixtureContractsDefineTest} writes.
 */
public final class VerifierFixtureFunctions {

  private static final ObjectMapper mapper = new ObjectMapper();

  private VerifierFixtureFunctions() {
  }

  /**
   * Registers every function in the contract
   */
  public static void registerAll(ContractVerifier verifier) {
    registerAllExceptConcatenate(verifier);
    verifier.registerFunction("concatenate", (String s, String n) ->
        toJson(fromJson(s, String.class) + fromJson(n, Integer.class)));
  }

  public static void registerAllExceptConcatenate(ContractVerifier verifier) {
    verifier.registerFunction("zeroArgs", () -> null);
    verifier.registerFunction("keyValueStore", (String key) ->
        toJson(fromJson(key, String.class).equals("foo") ? "bar" : null));
  }

  /**
   * Registers every function in the contract, but they all return the wrong value
   */
  public static void registerWronglyBehaving(ContractVerifier verifier) {
    verifier.registerFunction("zeroArgs", () -> toJson("not null"));
    verifier.registerFunction("concatenate",
        (String s, String n) -> toJson("not the concatenation"));
    verifier.registerFunction("keyValueStore", (String key) -> toJson("not bar"));
  }

  /**
   * Adds handlers for the contract's states. They do nothing, because the functions above don't
   * depend on the state.
   */
  public static ContractCaseConfigBuilder withStateHandlers(ContractCaseConfigBuilder config) {
    return config
        .stateHandler("The map is not null", StateHandler.setupFunction(() -> {}))
        .stateHandler("The key 'foo' is set to 'bar'", StateHandler.setupFunction(() -> {}));
  }

  private static <T> T fromJson(String json, Class<T> clazz) {
    try {
      return mapper.readValue(json, clazz);
    } catch (JsonProcessingException e) {
      throw new RuntimeException("Unable to parse argument", e);
    }
  }

  private static String toJson(String value) {
    try {
      return mapper.writeValueAsString(value);
    } catch (JsonProcessingException e) {
      throw new RuntimeException("Unable to serialise return value", e);
    }
  }
}
