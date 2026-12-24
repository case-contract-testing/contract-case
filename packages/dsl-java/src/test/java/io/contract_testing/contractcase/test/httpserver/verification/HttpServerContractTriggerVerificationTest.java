package io.contract_testing.contractcase.test.httpserver.verification;

import static org.assertj.core.api.Assertions.assertThat;

import io.contract_testing.contractcase.ContractVerifier;
import io.contract_testing.contractcase.configuration.ContractCaseConfig.ContractCaseConfigBuilder;
import io.contract_testing.contractcase.configuration.InteractionSetup;
import io.contract_testing.contractcase.configuration.PublishType;
import io.contract_testing.contractcase.configuration.TestErrorResponseFunction;
import io.contract_testing.contractcase.configuration.TestResponseFunction;
import io.contract_testing.contractcase.configuration.Trigger;
import io.contract_testing.contractcase.configuration.TriggerGroup;
import io.contract_testing.contractcase.configuration.TriggerGroups;
import io.contract_testing.contractcase.test.httpclient.implementation.User;
import io.contract_testing.contractcase.test.httpclient.implementation.YourApiClient;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Verifies the HTTP server contract written by {@code HttpServerExampleTest}. It's a contract for
 * the client, so it's verified with triggers that call the example API client.
 * <p>
 * Every response is registered under both its {@code returns …} and its plain description,
 * because contracts written by older ContractCase versions use the plain one.
 */
public class HttpServerContractTriggerVerificationTest {

  private static final String SERVER_NOT_READY = "The server is not ready";

  @FunctionalInterface
  private interface ClientCall<T> {

    T call(YourApiClient client) throws IOException;
  }

  private static <T> Trigger<T> withClient(ClientCall<T> call) {
    return (setupInfo) -> {
      try {
        return call.call(new YourApiClient(setupInfo.getMockSetup("baseUrl")));
      } catch (IOException e) {
        throw new RuntimeException(e);
      }
    };
  }

  private static <T> Map<String, TestResponseFunction<T>> successes(String response,
      TestResponseFunction<T> test) {
    return Map.of(response, test, "returns " + response, test);
  }

  private static Map<String, TestErrorResponseFunction> errors(String response,
      TestErrorResponseFunction test) {
    return Map.of(response, test, "returns " + response, test);
  }

  private final Trigger<String> getHealth = withClient(YourApiClient::getHealth);

  private final Trigger<String> getHealthWithBearerToken = (setupInfo) -> {
    try {
      return new YourApiClient(setupInfo.getMockSetup("baseUrl"), "token").getHealth();
    } catch (IOException e) {
      throw new RuntimeException(e);
    }
  };

  private final Trigger<String> getHealthNotModified = withClient(
      (client) -> client.getHealthIfNoneMatch("\"abc123\"")
  );

  private final TestErrorResponseFunction serverNotReady = (e, setupInfo) -> {
    assertThat(e.getMessage()).isEqualTo(SERVER_NOT_READY);
  };

  private final TestErrorResponseFunction userNotFound = (e, setupInfo) -> {
    assertThat(e.getMessage()).isEqualTo("User not found");
  };

  private final TestResponseFunction<User> userMatchesStateVariable = (user, setupInfo) -> {
    assertThat(user.userId()).isEqualTo(setupInfo.getStateVariable("userId"));
  };

  @Test
  @DisplayName("[VER-07] trigger groups for HTTP contracts")
  public void testVerifyWithTriggerGroups() {
    try (var verifier = new ContractVerifier(ContractCaseConfigBuilder.aContractCaseConfig()
        .consumerName("Java Example HTTP Request Consumer")
        .providerName("Java Example HTTP Request Provider")
        .publish(PublishType.NEVER)
        .build())) {

      verifier.runVerification(ContractCaseConfigBuilder.aContractCaseConfig()
          .printResults(true)
          .throwOnFail(true)
          .triggers(new TriggerGroups()
              // HS-01
              .addTriggerGroup(new TriggerGroup<>(
                  "an http \"GET\" request to \"/health\" with the following headers an object shaped like {accept: \"application/json\"} without a body",
                  getHealth,
                  successes(
                      "a (200) response with body an object shaped like {status: \"up\"}",
                      (String result, InteractionSetup setupInfo) -> {
                        assertThat(result).isEqualTo("up");
                      }
                  ),
                  Map.of()
              ))
              // HS-02, HS-04, HS-05
              .addTriggerGroup(new TriggerGroup<>(
                  "an http \"GET\" request to \"/health\" without a body",
                  getHealth,
                  successes(
                      "a (200) response with body an object shaped like {status: <any string>}",
                      (String result, InteractionSetup setupInfo) -> {
                        assertThat(result).isInstanceOf(String.class);
                      }
                  ),
                  combine(
                      errors(
                          "a (httpStatus 4XX | 5XX) response without a body",
                          serverNotReady
                      ),
                      errors(
                          "a (503) response with body an object shaped like {status: \"down\"}",
                          serverNotReady
                      )
                  )
              ))
              // HS-03
              .addTriggerGroup(new TriggerGroup<>(
                  "an http \"GET\" request to \"/health\" with the following headers an object shaped like {accept: \"application/json\",if-none-match: \"\"abc123\"\"} without a body",
                  getHealthNotModified,
                  successes(
                      "a (304) response without a body",
                      (String result, InteractionSetup setupInfo) -> {
                        assertThat(result).isEqualTo("not-modified");
                      }
                  ),
                  Map.of()
              ))
              // HS-06
              .addTriggerGroup(new TriggerGroup<>(
                  "an http \"GET\" request to \"/users/{{userId}}/tags\" without a body",
                  (setupInfo) -> withClient((client) -> client.getUserTags(
                      setupInfo.getStateVariable("userId"))).call(setupInfo),
                  successes(
                      "a (200) response with body an object shaped like {tags: an array where each entry matches <any string>}",
                      (List<String> tags, InteractionSetup setupInfo) -> {
                        assertThat(tags).isNotEmpty();
                      }
                  ),
                  Map.of()
              ))
              // HS-07, HS-08
              .addTriggerGroup(new TriggerGroup<>(
                  "an http \"GET\" request to \"/users\"?id={{userId}} without a body",
                  (setupInfo) -> withClient((client) -> client.getUserQuery(
                      setupInfo.getStateVariable("userId"))).call(setupInfo),
                  successes(
                      "a (200) response with body an object shaped like {userId: {{userId}}}",
                      userMatchesStateVariable
                  ),
                  errors("a (404) response without a body", userNotFound)
              ))
              // HS-09
              .addTriggerGroup(new TriggerGroup<>(
                  "an http \"GET\" request to \"/users/{{userId}}\" without a body",
                  (setupInfo) -> withClient((client) -> client.getUser(
                      setupInfo.getStateVariable("userId"))).call(setupInfo),
                  successes(
                      "a (200) response with body an object shaped like {userId: {{userId}}}",
                      userMatchesStateVariable
                  ),
                  Map.of()
              ))
              // HS-10
              .addTriggerGroup(new TriggerGroup<>(
                  "an http \"GET\" request to \"/users/123\" without a body",
                  withClient((client) -> client.getUser("123")),
                  Map.of(),
                  errors("a (404) response without a body", userNotFound)
              ))
              // HS-12
              .addTriggerGroup(new TriggerGroup<>(
                  "an http \"GET\" request to \"/health\" with the following headers an object shaped like {authorization: \"Bearer <any string>\"} without a body",
                  getHealthWithBearerToken,
                  successes(
                      "a (200) response with body an object shaped like {status: \"up\"}",
                      (String result, InteractionSetup setupInfo) -> {
                        assertThat(result).isEqualTo("up");
                      }
                  ),
                  Map.of()
              )))
          .build());
    }
  }

  private static Map<String, TestErrorResponseFunction> combine(
      Map<String, TestErrorResponseFunction> first,
      Map<String, TestErrorResponseFunction> second) {
    var combined = new HashMap<>(first);
    combined.putAll(second);
    return combined;
  }
}
