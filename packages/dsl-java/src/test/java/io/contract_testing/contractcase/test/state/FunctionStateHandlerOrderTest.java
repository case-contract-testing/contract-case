package io.contract_testing.contractcase.test.state;

import static io.contract_testing.contractcase.test.state.RecordedCalls.INTERACTION;
import static io.contract_testing.contractcase.test.state.RecordedCalls.setup;
import static io.contract_testing.contractcase.test.state.RecordedCalls.teardown;
import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.contract_testing.contractcase.ContractVerifier;
import io.contract_testing.contractcase.configuration.ContractCaseConfig.ContractCaseConfigBuilder;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * When state handlers run, for an interaction that calls a function.
 */
public class FunctionStateHandlerOrderTest {

  private static final String MAP_IS_NOT_NULL = "The map is not null";
  private static final String FOO_IS_BAR = "The key 'foo' is set to 'bar'";

  /**
   * Picks FN-CD-06 out of the function caller contract
   */
  private static final String FN_CD_06 = "keyValueStore(";

  private static final ObjectMapper mapper = new ObjectMapper();

  @Test
  @DisplayName("[FN-IV-03] state handlers run around the function")
  void stateHandlersRunAroundTheFunction() {
    var calls = new RecordedCalls();
    Map<String, String> store = new ConcurrentHashMap<>();

    try (var verifier = new ContractVerifier(
        CommittedContract.FUNCTION_CALLER.verifierConfig().build())) {
      verifier.registerFunction("keyValueStore", (String key) -> {
        calls.interaction();
        return toJson(store.get(fromJson(key)));
      });

      PreparedInteractions.runOnly(
          verifier,
          ContractCaseConfigBuilder.aContractCaseConfig()
              .throwOnFail(true)
              .stateHandler(MAP_IS_NOT_NULL,
                  calls.setupAndTeardown(MAP_IS_NOT_NULL, () -> {
                    store.clear();
                  }))
              .stateHandler(FOO_IS_BAR,
                  calls.setupAndTeardown(FOO_IS_BAR, () -> {
                    store.put("foo", "bar");
                  }))
              .build(),
          FN_CD_06);
    }

    var recorded = calls.list();
    assertThat(recorded).hasSize(5);
    assertThat(recorded.subList(0, 3))
        .containsExactly(setup(MAP_IS_NOT_NULL), setup(FOO_IS_BAR), INTERACTION);
    // The spec doesn't give an order for the teardowns
    assertThat(recorded.subList(3, 5))
        .containsExactlyInAnyOrder(teardown(MAP_IS_NOT_NULL), teardown(FOO_IS_BAR));
  }

  private static String fromJson(String json) {
    try {
      return mapper.readValue(json, String.class);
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
