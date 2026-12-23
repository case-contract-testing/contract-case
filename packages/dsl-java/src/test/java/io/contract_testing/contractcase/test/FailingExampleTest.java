package io.contract_testing.contractcase.test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.contract_testing.contractcase.ContractDefiner;
import io.contract_testing.contractcase.InteractionDefinition;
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
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

public class FailingExampleTest {

  private static final ContractDefiner contract = new ContractDefiner(
      ContractCaseConfig.ContractCaseConfigBuilder.aContractCaseConfig()
          .consumerName("failing example consumer")
          .providerName("failing example provider")
          .publish(PublishType.NEVER)
          .logLevel(LogLevel.NONE)
          .printResults(false)
          // .logLevel(LogLevel.MAINTAINER_DEBUG)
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
  @DisplayName("[CORE-RPT-06 to CORE-RPT-11] failing triggers and test responses")
  public void failingTrigger() {
    // [CORE-RPT-06]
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
          .contains("FailingExampleTest.java");
    });
    // [CORE-RPT-07]
    // exception in throwing interaction trigger should fail with verify error, as
    // the
    // trigger's failure is passed to the verify method, which should fail the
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
              .contains("FailingExampleTest.java");
        });

    // [CORE-RPT-08]
    // Assertion error in failure trigger should fail the test with configuration
    // error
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
              .contains("FailingExampleTest.java");
        });

    // [CORE-RPT-09]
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
              .contains("FailingExampleTest.java");
        });

    // [CORE-RPT-10]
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
              .contains("FailingExampleTest.java");
        });

    // [CORE-RPT-11]
    // Recording contract should throw an error
    assertThatThrownBy(contract::endRecord).

        isInstanceOf(ContractCaseExpectationsNotMet.class).satisfies((e) -> {
          assertThat(((ContractCaseExpectationsNotMet) e).userFacingStackTrace()).isEqualTo(
              "");
        });
    ;

  }

}
