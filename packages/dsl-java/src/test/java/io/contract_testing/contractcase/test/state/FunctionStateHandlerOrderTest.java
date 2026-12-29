package io.contract_testing.contractcase.test.state;

import static io.contract_testing.contractcase.test.state.RecordedCalls.INTERACTION;
import static io.contract_testing.contractcase.test.state.RecordedCalls.setup;
import static io.contract_testing.contractcase.test.state.RecordedCalls.teardown;
import static io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureContractsDefineTest.FC_CONSUMER;
import static io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureContractsDefineTest.FC_PROVIDER;
import static io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureContractsDefineTest.FN_IV_03_CONTRACT_DIR;
import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.contract_testing.contractcase.ContractVerifier;
import io.contract_testing.contractcase.configuration.ContractCaseConfig.ContractCaseConfigBuilder;
import io.contract_testing.contractcase.configuration.PublishType;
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

  private static final ObjectMapper mapper = new ObjectMapper();

  @Test
  @DisplayName("[FN-IV-03] state handlers run around the function")
  void stateHandlersRunAroundTheFunction() {
    var calls = new RecordedCalls();
    Map<String, String> store = new ConcurrentHashMap<>();

    try (var verifier = new ContractVerifier(
        ContractCaseConfigBuilder.aContractCaseConfig()
            .consumerName(FC_CONSUMER)
            .providerName(FC_PROVIDER)
            // This contract has only the FN-CD-06 interaction
            .contractDir(FN_IV_03_CONTRACT_DIR)
            .publish(PublishType.NEVER)
            .throwOnFail(true)
            .stateHandler(MAP_IS_NOT_NULL,
                calls.setupAndTeardown(MAP_IS_NOT_NULL, () -> {
                  store.clear();
                }))
            .stateHandler(FOO_IS_BAR,
                calls.setupAndTeardown(FOO_IS_BAR, () -> {
                  store.put("foo", "bar");
                }))
            .build())) {
      verifier.registerFunction("keyValueStore", (String key) -> {
        calls.interaction();
        return toJson(store.get(fromJson(key)));
      });

      WholeContract.verify(verifier);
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
