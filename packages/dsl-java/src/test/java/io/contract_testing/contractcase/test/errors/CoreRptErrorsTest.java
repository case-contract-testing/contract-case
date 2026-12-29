package io.contract_testing.contractcase.test.errors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.contract_testing.contractcase.ContractDefiner;
import io.contract_testing.contractcase.InteractionDefinition;
import io.contract_testing.contractcase.configuration.ChangedContractsBehaviour;
import io.contract_testing.contractcase.configuration.ContractCaseConfig.ContractCaseConfigBuilder;
import io.contract_testing.contractcase.configuration.ContractCaseConfig;
import io.contract_testing.contractcase.configuration.IndividualFailedTestConfig.IndividualFailedTestConfigBuilder;
import io.contract_testing.contractcase.configuration.IndividualSuccessTestConfig.IndividualSuccessTestConfigBuilder;
import io.contract_testing.contractcase.configuration.LogLevel;
import io.contract_testing.contractcase.configuration.PublishType;
import io.contract_testing.contractcase.configuration.Trigger;
import io.contract_testing.contractcase.dsl.interactions.http.WillSendHttpRequest;
import io.contract_testing.contractcase.dsl.matchers.convenience.NamedMatch;
import io.contract_testing.contractcase.dsl.matchers.http.HttpRequest;
import io.contract_testing.contractcase.dsl.matchers.http.HttpResponse;
import io.contract_testing.contractcase.dsl.states.InState;
import io.contract_testing.contractcase.exceptions.ContractCaseConfigurationError;
import io.contract_testing.contractcase.exceptions.ContractCaseExpectationsNotMet;
import io.contract_testing.contractcase.exceptions.HasUserFacingStackTrace;
import io.contract_testing.contractcase.test.httpclient.implementation.YourApiClient;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.io.TempDir;

/**
 * CORE-RPT-06 to CORE-RPT-11 share one definer and run in order, so that we can assert that
 * endRecord() fails after the failed interactions.
 */
@DisplayName("CORE-RPT: errors and how they are reported")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class CoreRptErrorsTest {

  private static final ContractDefiner contract = new ContractDefiner(
      ContractCaseConfig.ContractCaseConfigBuilder.aContractCaseConfig()
          .consumerName("failing example consumer")
          .providerName("failing example provider")
          .publish(PublishType.NEVER)
          .logLevel(LogLevel.NONE)
          .printResults(false)
          .build());

  Trigger<String> triggerFails = (setupInfo) -> {
    throw new RuntimeException("This is meant to fail");
  };

  Trigger<String> getHealth = (setupInfo) -> {
    try {
      return new YourApiClient(setupInfo.getMockSetup("baseUrl")).getHealth();
    } catch (IOException e) {
      throw new RuntimeException(e);
    }
  };

  @Test
  @Order(1)
  @DisplayName("[CORE-RPT-06] a trigger that throws")
  void triggerThrows() {
    // exception in runInteraction trigger should return configuration error
    assertThatThrownBy(() -> {
      contract.runInteraction(
          new InteractionDefinition<>(
              List.of(new InState("Server is up")),
              WillSendHttpRequest.builder()
                  .request(new NamedMatch(
                      "Get health",
                      HttpRequest.builder()
                          .path("/health")
                          .method("GET")
                          .build()))
                  .response(HttpResponse.builder()
                      .status(200)
                      .body(Map.ofEntries(Map.entry("status", "up")))
                      .build())
                  .build()),
          IndividualSuccessTestConfigBuilder.<String>builder()
              .withProviderName("failing example provider")
              .withTrigger(triggerFails)
              .withTestResponse((status, setupInfo) -> {
                assertThat(status).isEqualTo("up");
              }));
    }).isInstanceOf(ContractCaseConfigurationError.class).satisfies((e) -> {
      assertThat(((HasUserFacingStackTrace) e).userFacingStackTrace())
          .contains("CoreRptErrorsTest.java");
    });
  }

  @Test
  @Order(2)
  @DisplayName("[CORE-RPT-07] a trigger that throws, in a throwing interaction, with a failing testErrorResponse")
  void testErrorResponseFails() {
    // exception in throwing interaction trigger should fail with verify error, as
    // the trigger's failure is passed to the verify method, which should fail the
    // assertion.
    assertThatThrownBy(() -> {
      contract.runThrowingInteraction(
          new InteractionDefinition<>(
              List.of(new InState("Server is broken")),
              WillSendHttpRequest.builder()
                  .request(new NamedMatch(
                      "Get health",
                      HttpRequest.builder()
                          .path("/health")
                          .method("GET")
                          .build()))
                  .response(HttpResponse.builder()
                      .status(503)
                      .build())
                  .build()),
          IndividualFailedTestConfigBuilder.<String>builder()
              .withProviderName("failing example provider")
              .withTrigger(triggerFails)
              .withTestErrorResponse((exception, setupInfo) -> {
                assertThat(exception.getMessage()).isEqualTo("The server is not ready");
              }));
    }).isInstanceOf(ContractCaseExpectationsNotMet.class)
        .satisfies((e) -> {
          assertThat(((HasUserFacingStackTrace) e).userFacingStackTrace())
              .contains("CoreRptErrorsTest.java");
        });
  }

  @Test
  @Order(3)
  @DisplayName("[CORE-RPT-08] an assertion error in the trigger, in a throwing interaction")
  void triggerAssertionErrorInThrowingInteraction() {
    // Assertion error in failure trigger should fail the test with configuration error
    assertThatThrownBy(() -> {
      contract.runThrowingInteraction(
          new InteractionDefinition<>(
              List.of(new InState("Server is broken")),
              WillSendHttpRequest.builder()
                  .request(new NamedMatch(
                      "Get health",
                      HttpRequest.builder()
                          .path("/health")
                          .method("GET")
                          .build()))
                  .response(HttpResponse.builder()
                      .status(503)
                      .build())
                  .build()),
          IndividualFailedTestConfigBuilder.<String>builder()
              .withProviderName("failing example provider")
              .withTrigger((interactionSetup) -> {
                // This assertion is expected to fail
                assertThat(interactionSetup.toString()).isEqualTo("This is meant to fail");
                throw new RuntimeException("This shouldn't be reachable");
              })
              .withTestErrorResponse((exception, setupInfo) -> {
                assertThat(exception.getMessage()).isEqualTo("The server is not ready");
              }));
    }).isInstanceOf(ContractCaseConfigurationError.class)
        .satisfies((e) -> {
          assertThat(((HasUserFacingStackTrace) e).userFacingStackTrace())
              .contains("CoreRptErrorsTest.java");
        });
  }

  @Test
  @Order(4)
  @DisplayName("[CORE-RPT-09] a failing testResponse")
  void testResponseFails() {
    // A failing assertion in the test response should fail with a verify error
    assertThatThrownBy(() -> {
      contract.runInteraction(
          new InteractionDefinition<>(
              List.of(new InState("Server is broken")),
              WillSendHttpRequest.builder()
                  .request(new NamedMatch(
                      "Get health",
                      HttpRequest.builder()
                          .path("/health")
                          .method("GET")
                          .build()))
                  .response(HttpResponse.builder()
                      .status(200)
                      .body(Map.ofEntries(Map.entry("status", "up")))
                      .build())
                  .build()),
          IndividualSuccessTestConfigBuilder.<String>builder()
              .withProviderName("failing example provider")
              .withTrigger(getHealth)
              .withTestResponse((data, setupInfo) -> {
                assertThat(data).isEqualTo("It doesn't equal this");
              }));
    }).isInstanceOf(ContractCaseExpectationsNotMet.class)
        .satisfies((e) -> {
          assertThat(((HasUserFacingStackTrace) e).userFacingStackTrace())
              .contains("CoreRptErrorsTest.java");
        });
  }

  @Test
  @Order(5)
  @DisplayName("[CORE-RPT-10] an assertion error in the trigger")
  void triggerAssertionError() {
    // Assertion error in success trigger should fail with configuration error
    assertThatThrownBy(() -> {
      contract.runInteraction(
          new InteractionDefinition<>(
              List.of(new InState("Server is up")),
              WillSendHttpRequest.builder()
                  .request(new NamedMatch(
                      "Get health",
                      HttpRequest.builder()
                          .path("/health")
                          .method("GET")
                          .build()))
                  .response(HttpResponse.builder()
                      .status(200)
                      .body(Map.ofEntries(Map.entry("status", "up")))
                      .build())
                  .build()),
          IndividualSuccessTestConfigBuilder.<String>builder()
              .withProviderName("failing example provider")
              .withTrigger((interactionSetup) -> {
                throw new AssertionError("This is meant to fail");
              })
              .withTestResponse((data, setupInfo) -> {
                assertThat(data).isEqualTo("It doesn't equal this");
              }));
    }).isInstanceOf(ContractCaseConfigurationError.class)
        .satisfies((e) -> {
          assertThat(((HasUserFacingStackTrace) e).userFacingStackTrace())
              .contains("CoreRptErrorsTest.java");
        });
  }

  @Test
  @Order(6)
  @DisplayName("[CORE-RPT-11] endRecord() after failed interactions")
  void endRecordAfterFailures() {
    // Recording contract should throw an error
    assertThatThrownBy(contract::endRecord)
        .isInstanceOf(ContractCaseExpectationsNotMet.class)
        .satisfies((e) -> assertThat(
            ((ContractCaseExpectationsNotMet) e).userFacingStackTrace()).isEqualTo(""));
  }

  // The tests from here each use their own definer, writing to a temporary directory

  @TempDir
  Path contractDir;

  private ContractDefiner ownContract;

  @BeforeEach
  void setUp() {
    ownContract = new ContractDefiner(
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
  @Order(7)
  @DisplayName("[CORE-RPT-12] willSendHttpRequest with no trigger")
  void missingTrigger() {
    assertConfigurationError(
        () -> ownContract.runInteraction(
            new InteractionDefinition<>(
                List.of(new InState("Server is up")),
                WillSendHttpRequest.builder()
                    .request(getHealth())
                    .response(healthUp())
                    .build())),
        "MISSING_TRIGGER_FUNCTION");
  }

  @Test
  @Order(8)
  @DisplayName("[CORE-RPT-13] a trigger with no testResponse")
  void missingTestResponse() {
    assertConfigurationError(
        () -> ownContract.runInteraction(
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
  @Order(9)
  @DisplayName("[CORE-RPT-13] a trigger with no testErrorResponse, in a throwing interaction")
  void missingTestErrorResponse() {
    assertConfigurationError(
        () -> ownContract.runThrowingInteraction(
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
}
