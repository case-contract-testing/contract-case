package io.contract_testing.contractcase.test.function.verification;

import static io.contract_testing.contractcase.test.state.RecordedCalls.INTERACTION;
import static io.contract_testing.contractcase.test.state.RecordedCalls.setup;
import static io.contract_testing.contractcase.test.state.RecordedCalls.teardown;
import static io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureContractsDefineTest.FC_CONSUMER;
import static io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureContractsDefineTest.FC_PROVIDER;
import static io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureContractsDefineTest.FN_IV_03_CONTRACT_DIR;
import static io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureContractsDefineTest.VERIFIER_FIXTURE_CONTRACTS_DIR;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.contract_testing.contractcase.ContractVerifier;
import io.contract_testing.contractcase.configuration.ContractCaseConfig.ContractCaseConfigBuilder;
import io.contract_testing.contractcase.configuration.LogLevel;
import io.contract_testing.contractcase.configuration.PublishType;
import io.contract_testing.contractcase.exceptions.ContractCaseConfigurationError;
import io.contract_testing.contractcase.test.state.RecordedCalls;
import io.contract_testing.contractcase.test.state.WholeContract;
import io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureFunctions;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("FN-IV: verifying function implementers")
public class FnIvVerifyTest {

  private static final String MAP_IS_NOT_NULL = "The map is not null";
  private static final String FOO_IS_BAR = "The key 'foo' is set to 'bar'";

  private static final ObjectMapper mapper = new ObjectMapper();

  @Test
  @DisplayName("[FN-IV-01] registerFunction on the verifier")
  public void testVerify() {
    var functions = new FunctionCallerFunctions();
    try (var verifier = new ContractVerifier(
        ContractCaseConfigBuilder.aContractCaseConfig()
            .consumerName("function caller")
            .providerName("function execution")
            .publish(PublishType.NEVER)
            .build())) {
      functions.registerAll(verifier);

      verifier.runVerification(
          functions.withStateHandlers(ContractCaseConfigBuilder.aContractCaseConfig())
              .printResults(true)
              .throwOnFail(true)
              .build());
    }
  }

  @Test
  @DisplayName("[FN-IV-02] a function that isn't registered fails with MISSING_REGISTERED_FUNCTION")
  void functionNotRegistered() {
    try (var verifier = new ContractVerifier(
        ContractCaseConfigBuilder.aContractCaseConfig()
            .consumerName(FC_CONSUMER)
            .providerName(FC_PROVIDER)
            .contractDir(VERIFIER_FIXTURE_CONTRACTS_DIR)
            .publish(PublishType.NEVER)
            .build())) {
      VerifierFixtureFunctions.registerAllExceptConcatenate(verifier);

      assertThatThrownBy(() -> verifier.runVerification(
          VerifierFixtureFunctions.withStateHandlers(ContractCaseConfigBuilder.aContractCaseConfig())
              // Don't print logs or results, the failure is expected
              .logLevel(LogLevel.NONE)
              .printResults(false)
              .throwOnFail(true)
              .build()))
          .isInstanceOf(ContractCaseConfigurationError.class)
          .satisfies((e) -> assertThat(((ContractCaseConfigurationError) e).getErrorCode())
              .isEqualTo("MISSING_REGISTERED_FUNCTION"));
    }
  }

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
