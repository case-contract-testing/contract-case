package io.contract_testing.contractcase.test.errors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.contract_testing.contractcase.ContractDefiner;
import io.contract_testing.contractcase.InteractionDefinition;
import io.contract_testing.contractcase.configuration.ChangedContractsBehaviour;
import io.contract_testing.contractcase.configuration.ContractCaseConfig.ContractCaseConfigBuilder;
import io.contract_testing.contractcase.configuration.IndividualFailedTestConfig.IndividualFailedTestConfigBuilder;
import io.contract_testing.contractcase.configuration.IndividualSuccessTestConfig.IndividualSuccessTestConfigBuilder;
import io.contract_testing.contractcase.configuration.LogLevel;
import io.contract_testing.contractcase.configuration.PublishType;
import io.contract_testing.contractcase.configuration.StateHandler;
import io.contract_testing.contractcase.dsl.interactions.functions.WillReceiveFunctionCall;
import io.contract_testing.contractcase.dsl.interactions.http.WillReceiveHttpRequest;
import io.contract_testing.contractcase.dsl.interactions.http.WillSendHttpRequest;
import io.contract_testing.contractcase.dsl.matchers.http.HttpRequest;
import io.contract_testing.contractcase.dsl.matchers.http.HttpResponse;
import io.contract_testing.contractcase.dsl.states.InState;
import io.contract_testing.contractcase.exceptions.ContractCaseConfigurationError;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Configuration errors for missing parts of a definition: state handlers, triggers and registered
 * functions. Each test uses its own definer, writing to a temporary directory.
 */
public class MissingConfigurationErrorsTest {

  /**
   * Nothing listens here. Each error is raised before ContractCase sends a request.
   */
  private static final String UNUSED_BASE_URL = "http://localhost:8149";

  @TempDir
  Path contractDir;

  private ContractDefiner contract;

  @BeforeEach
  void setUp() {
    contract = new ContractDefiner(
        ContractCaseConfigBuilder.aContractCaseConfig()
            .consumerName("Java Missing Configuration Consumer")
            .providerName("Java Missing Configuration Provider")
            .contractDir(contractDir.toString())
            .changedContracts(ChangedContractsBehaviour.OVERWRITE)
            .publish(PublishType.NEVER)
            // Don't print logs or results, the failures are expected
            .logLevel(LogLevel.NONE)
            .printResults(false)
            .build());
  }

  private static HttpRequest getHealth() {
    return HttpRequest.builder()
        .method("GET")
        .path("/health")
        .headers(Map.of("accept", "application/json"))
        .build();
  }

  private static HttpResponse healthUp() {
    return HttpResponse.builder()
        .status(200)
        .body(Map.of("status", "up"))
        .build();
  }

  private static void assertConfigurationError(ThrowingCallable call, String errorCode) {
    assertThatThrownBy(call)
        .isInstanceOf(ContractCaseConfigurationError.class)
        .satisfies((e) -> assertThat(((ContractCaseConfigurationError) e).getErrorCode())
            .isEqualTo(errorCode));
  }

  @Test
  @DisplayName("[CORE-STATE-15] a state with no state handler, in a provider-driven definition")
  void missingStateHandler() {
    assertConfigurationError(
        () -> contract.runInteraction(
            new InteractionDefinition<>(
                List.of(new InState("Server is up")),
                WillReceiveHttpRequest.builder()
                    .request(getHealth())
                    .response(healthUp())
                    .build()),
            IndividualSuccessTestConfigBuilder.<String>builder()
                .mockConfig("http", Map.of("baseUrlUnderTest", UNUSED_BASE_URL))),
        "MISSING_STATE_HANDLER");
  }

  @Test
  @DisplayName("[CORE-RPT-12] willSendHttpRequest with no trigger")
  void missingTrigger() {
    assertConfigurationError(
        () -> contract.runInteraction(
            new InteractionDefinition<>(
                List.of(new InState("Server is up")),
                WillSendHttpRequest.builder()
                    .request(getHealth())
                    .response(healthUp())
                    .build())),
        "MISSING_TRIGGER_FUNCTION");
  }

  @Test
  @DisplayName("[CORE-RPT-13] a trigger with no testResponse")
  void missingTestResponse() {
    assertConfigurationError(
        () -> contract.runInteraction(
            new InteractionDefinition<>(
                List.of(new InState("Server is up")),
                WillSendHttpRequest.builder()
                    .request(getHealth())
                    .response(healthUp())
                    .build()),
            IndividualSuccessTestConfigBuilder.<String>builder()
                .withTrigger((setupInfo) -> "unused")),
        "MISSING_TEST_FUNCTION");
  }

  @Test
  @DisplayName("[CORE-RPT-13] a trigger with no testErrorResponse, in a throwing interaction")
  void missingTestErrorResponse() {
    assertConfigurationError(
        () -> contract.runThrowingInteraction(
            new InteractionDefinition<>(
                List.of(new InState("Server is down")),
                WillSendHttpRequest.builder()
                    .request(getHealth())
                    .response(HttpResponse.builder().status(503).build())
                    .build()),
            IndividualFailedTestConfigBuilder.<String>builder()
                .withTrigger((setupInfo) -> "unused")),
        "MISSING_TEST_FUNCTION");
  }

  @Test
  @DisplayName("[CORE-STATE-18] two handlers for one state")
  void twoHandlersForOneState() {
    var handler = StateHandler.setupFunction(() -> {
    });

    assertConfigurationError(
        () -> ContractCaseConfigBuilder.aContractCaseConfig()
            .stateHandler("The value is 1", handler)
            .stateHandler("The value is 1", handler),
        "INVALID_CONFIG");
    assertConfigurationError(
        () -> IndividualSuccessTestConfigBuilder.<String>builder()
            .stateHandler("The value is 1", handler)
            .stateHandler("The value is 1", handler),
        "INVALID_CONFIG");
    assertConfigurationError(
        () -> IndividualFailedTestConfigBuilder.<String>builder()
            .stateHandler("The value is 1", handler)
            .stateHandler("The value is 1", handler),
        "INVALID_CONFIG");
  }

  @Test
  @DisplayName("[FN-ID-12] willReceiveFunctionCall for a handle that isn't registered")
  void missingRegisteredFunction() {
    assertConfigurationError(
        () -> contract.runInteraction(
            new InteractionDefinition<>(
                List.of(),
                WillReceiveFunctionCall.builder()
                    .functionName("NOT REGISTERED")
                    .arguments(List.of())
                    .returnValue("anything")
                    .build())),
        "MISSING_REGISTERED_FUNCTION");
  }
}
